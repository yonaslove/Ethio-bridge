package com.ethiobridge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Pluggable S3 / Cloudflare R2 Object Storage adapter using pure-Java AWS Signature Version 4.
 * Offloads large deliverables from PostgreSQL BYTEA storage when APP_STORAGE_PROVIDER=s3.
 */
@Service
public class ObjectStorageService {

    private static final Logger log = LoggerFactory.getLogger(ObjectStorageService.class);
    private static final DateTimeFormatter AMZ_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter DATE_STAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Value("${app.storage.provider:database}")
    private String storageProvider;

    @Value("${app.storage.s3.endpoint:}")
    private String endpoint;

    @Value("${app.storage.s3.bucket:}")
    private String bucket;

    @Value("${app.storage.s3.region:auto}")
    private String region;

    @Value("${app.storage.s3.access-key:}")
    private String accessKey;

    @Value("${app.storage.s3.secret-key:}")
    private String secretKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public boolean isS3Enabled() {
        return "s3".equalsIgnoreCase(storageProvider)
                && endpoint != null && !endpoint.isBlank()
                && bucket != null && !bucket.isBlank()
                && accessKey != null && !accessKey.isBlank()
                && secretKey != null && !secretKey.isBlank();
    }

    public boolean uploadObject(String objectKey, byte[] data, String contentType) {
        if (!isS3Enabled()) {
            return false;
        }
        try {
            String cleanEndpoint = endpoint.replaceAll("/+$", "");
            String urlStr = cleanEndpoint + "/" + bucket + "/" + encodePath(objectKey);
            URI uri = URI.create(urlStr);

            ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
            String amzDate = AMZ_DATE_FMT.format(now);
            String dateStamp = DATE_STAMP_FMT.format(now);
            String payloadHash = sha256Hex(data);
            String resolvedRegion = (region == null || region.isBlank()) ? "us-east-1" : region.trim();

            String canonicalHeaders = "host:" + uri.getHost() + "\n"
                    + "x-amz-content-sha256:" + payloadHash + "\n"
                    + "x-amz-date:" + amzDate + "\n";
            String signedHeaders = "host;x-amz-content-sha256;x-amz-date";

            String canonicalRequest = "PUT\n"
                    + uri.getRawPath() + "\n\n"
                    + canonicalHeaders + "\n"
                    + signedHeaders + "\n"
                    + payloadHash;

            String credentialScope = dateStamp + "/" + resolvedRegion + "/s3/aws4_request";
            String stringToSign = "AWS4-HMAC-SHA256\n" + amzDate + "\n" + credentialScope + "\n" + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
            byte[] signingKey = getSignatureKey(secretKey, dateStamp, resolvedRegion, "s3");
            String signature = HexFormat.of().formatHex(hmacSha256(signingKey, stringToSign));

            String authorization = "AWS4-HMAC-SHA256 Credential=" + accessKey + "/" + credentialScope
                    + ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofSeconds(30))
                    .header("x-amz-date", amzDate)
                    .header("x-amz-content-sha256", payloadHash)
                    .header("Content-Type", contentType != null ? contentType : "application/octet-stream")
                    .header("Authorization", authorization)
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(data))
                    .build();

            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                return true;
            }
            log.warn("S3/R2 upload failed with HTTP {}: {}", res.statusCode(), res.body());
            return false;
        } catch (Exception ex) {
            log.warn("S3/R2 upload error for {}: {}", objectKey, ex.getMessage());
            return false;
        }
    }

    public Optional<byte[]> downloadObject(String objectKey) {
        if (!isS3Enabled()) {
            return Optional.empty();
        }
        try {
            String presigned = generatePresignedGetUrl(objectKey, 120);
            if (presigned == null) return Optional.empty();

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(presigned))
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();

            HttpResponse<byte[]> res = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                return Optional.ofNullable(res.body());
            }
            return Optional.empty();
        } catch (Exception ex) {
            log.debug("S3/R2 fetch missed for {}: {}", objectKey, ex.getMessage());
            return Optional.empty();
        }
    }

    public String generatePresignedGetUrl(String objectKey, int expiresSeconds) {
        if (!isS3Enabled()) {
            return null;
        }
        try {
            String cleanEndpoint = endpoint.replaceAll("/+$", "");
            URI baseUri = URI.create(cleanEndpoint + "/" + bucket + "/" + encodePath(objectKey));
            ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
            String amzDate = AMZ_DATE_FMT.format(now);
            String dateStamp = DATE_STAMP_FMT.format(now);
            String resolvedRegion = (region == null || region.isBlank()) ? "us-east-1" : region.trim();
            String credentialScope = dateStamp + "/" + resolvedRegion + "/s3/aws4_request";

            String query = "X-Amz-Algorithm=AWS4-HMAC-SHA256"
                    + "&X-Amz-Credential=" + urlEncode(accessKey + "/" + credentialScope)
                    + "&X-Amz-Date=" + amzDate
                    + "&X-Amz-Expires=" + Math.max(60, Math.min(expiresSeconds, 86400))
                    + "&X-Amz-SignedHeaders=host";

            String canonicalRequest = "GET\n"
                    + baseUri.getRawPath() + "\n"
                    + query + "\n"
                    + "host:" + baseUri.getHost() + "\n\n"
                    + "host\n"
                    + "UNSIGNED-PAYLOAD";

            String stringToSign = "AWS4-HMAC-SHA256\n" + amzDate + "\n" + credentialScope + "\n"
                    + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
            byte[] signingKey = getSignatureKey(secretKey, dateStamp, resolvedRegion, "s3");
            String signature = HexFormat.of().formatHex(hmacSha256(signingKey, stringToSign));

            return baseUri + "?" + query + "&X-Amz-Signature=" + signature;
        } catch (Exception ex) {
            log.warn("Failed to create S3 presigned URL: {}", ex.getMessage());
            return null;
        }
    }

    private String encodePath(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8).replace("+", "%20").replace("%2F", "/");
    }

    private String urlEncode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private byte[] getSignatureKey(String key, String dateStamp, String regionName, String serviceName) throws Exception {
        byte[] kSecret = ("AWS4" + key).getBytes(StandardCharsets.UTF_8);
        byte[] kDate = hmacSha256(kSecret, dateStamp);
        byte[] kRegion = hmacSha256(kDate, regionName);
        byte[] kService = hmacSha256(kRegion, serviceName);
        return hmacSha256(kService, "aws4_request");
    }

    private byte[] hmacSha256(byte[] key, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private String sha256Hex(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(data));
    }
}
