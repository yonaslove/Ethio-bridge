package com.ethiobridge.controller;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.StoredFile;
import com.ethiobridge.repository.StoredFileRepository;
import com.ethiobridge.service.ObjectStorageService;
import com.ethiobridge.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@RestController
@RequestMapping("/api/v1/files")
public class FileUploadController {

    private final Path uploadDir = Paths.get("./uploads").toAbsolutePath().normalize();
    private static final long MAX_FILE_SIZE_KYC = 10 * 1024 * 1024; // 10 MB for KYC documents
    private static final long MAX_FILE_SIZE_DELIVERABLE = 100 * 1024 * 1024; // 100 MB for deliverables, video, exe, voice, archives
    private static final Set<String> ALLOWED_KYC_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/msword"
    );

    private static final Logger log = LoggerFactory.getLogger(FileUploadController.class);
    private final UserService userService;
    private final String signingSecret;
    private final StoredFileRepository storedFileRepository;
    private ObjectStorageService objectStorageService;

    private static final long MAX_DB_PERSIST_BYTES = 25 * 1024 * 1024; // Persist up to 25 MB files in PostgreSQL across container restarts

    @Autowired(required = false)
    public void setObjectStorageService(ObjectStorageService objectStorageService) {
        this.objectStorageService = objectStorageService;
    }

    public FileUploadController(UserService userService,
                                @Value("${app.security.file-signing-secret:ethiobridge-kyc-storage-secret-key-2026-auth}") String signingSecret) {
        this(userService, signingSecret, null);
    }

    @Autowired
    public FileUploadController(UserService userService,
                                @Value("${app.security.file-signing-secret:ethiobridge-kyc-storage-secret-key-2026-auth}") String signingSecret,
                                @Autowired(required = false) StoredFileRepository storedFileRepository) {
        this.userService = userService;
        this.signingSecret = signingSecret;
        this.storedFileRepository = storedFileRepository;
        try {
            Files.createDirectories(uploadDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize upload folder", e);
        }
    }

    @PostMapping("/upload")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file,
                                                          @RequestParam(value = "category", defaultValue = "GENERAL") String category,
                                                          Authentication auth) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot upload an empty file");
        }

        boolean isKyc = "KYC".equalsIgnoreCase(category);
        long maxPermitted = isKyc ? MAX_FILE_SIZE_KYC : MAX_FILE_SIZE_DELIVERABLE;

        if (file.getSize() > maxPermitted) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "File exceeds maximum permitted size of " + (maxPermitted / (1024 * 1024)) + " MB");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "deliverable";
        String extension = getFileExtension(originalName).toLowerCase();
        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = detectContentTypeFromExtension(extension);
        }

        String lowerMime = contentType.toLowerCase();
        if ("text/html".equals(lowerMime) || "application/javascript".equals(lowerMime) || "text/javascript".equals(lowerMime)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file format: HTML/script uploads are not permitted.");
        }

        if (isKyc) {
            // Strict KYC verification checks
            if (!ALLOWED_KYC_MIME_TYPES.contains(contentType.toLowerCase())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file format for KYC. Allowed types: JPG, PNG, WEBP, PDF, DOCX");
            }
            byte[] magic = new byte[16];
            try (InputStream is = file.getInputStream()) {
                int read = is.read(magic);
                if (read < 4 || !matchesMagicBytes(magic, read)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Invalid file format. Binary magic bytes do not match allowed types (JPG, PNG, WEBP, PDF, DOCX).");
                }
            } catch (ResponseStatusException rse) {
                throw rse;
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read file stream");
            }
        }

        String fileType = determineFileTypeCategory(extension, contentType);

        AppUser user = userService.getOrCreateCurrentUser(auth);
        String userIdStr = user.getId().toString();

        String cleanOriginalName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String storedFilename = UUID.randomUUID().toString() + "__cat-" + category.toUpperCase() + "__u-" + userIdStr + "__" + cleanOriginalName;

        try {
            Path targetLocation = uploadDir.resolve(storedFilename).normalize();
            if (!targetLocation.startsWith(uploadDir)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path");
            }
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            scanUploadedFileForSafety(targetLocation, extension, lowerMime);

            if (objectStorageService != null && objectStorageService.isS3Enabled()) {
                try {
                    objectStorageService.uploadObject(storedFilename, Files.readAllBytes(targetLocation), contentType);
                } catch (Exception s3Ex) {
                    log.warn("S3/R2 offload failed for {}: {}", storedFilename, s3Ex.getMessage());
                }
            } else if (storedFileRepository != null && file.getSize() <= MAX_DB_PERSIST_BYTES) {
                try {
                    StoredFile dbFile = new StoredFile();
                    dbFile.setStoredFilename(storedFilename);
                    dbFile.setOriginalName(originalName);
                    dbFile.setContentType(contentType);
                    dbFile.setFileSize(file.getSize());
                    dbFile.setFileData(Files.readAllBytes(targetLocation));
                    storedFileRepository.save(dbFile);
                } catch (Exception dbEx) {
                    log.warn("Could not persist file {} to PostgreSQL stored_files backup: {}", storedFilename, dbEx.getMessage());
                }
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file");
        }

        // Deliverables use 30-day signed URL expiration so clients can review comfortably
        long ttlSeconds = isKyc ? 15 * 60 : 30L * 24 * 3600;
        String signedUrl = generateSignedUrl(storedFilename, ttlSeconds);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("filename", storedFilename);
        response.put("originalName", originalName);
        response.put("fileUrl", "/api/v1/files/" + storedFilename);
        response.put("signedUrl", signedUrl);
        response.put("contentType", contentType);
        response.put("fileType", fileType);
        response.put("size", file.getSize());
        response.put("category", category.toUpperCase());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{filename:.+}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadFile(@PathVariable String filename,
                                                 @RequestParam(value = "download", defaultValue = "false") boolean download,
                                                 Authentication auth) {
        verifyOwnershipOrAdmin(filename, auth);
        Path filePath = resolveAndVerifyPath(filename);
        return serveResource(filePath, filename, download);
    }

    public ResponseEntity<Resource> downloadFile(String filename, Authentication auth) {
        return downloadFile(filename, false, auth);
    }

    @GetMapping("/signed/{filename:.+}")
    public ResponseEntity<Resource> downloadSignedFile(@PathVariable String filename,
                                                       @RequestParam("expires") long expires,
                                                       @RequestParam("sig") String sig,
                                                       @RequestParam(value = "download", defaultValue = "false") boolean download) {
        if (System.currentTimeMillis() > expires) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Signed document link has expired");
        }

        String expectedSig = computeHmac(filename + ":" + expires);
        if (!MessageDigest.isEqual(expectedSig.getBytes(StandardCharsets.UTF_8), sig.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid document signature or tampered URL");
        }

        Path filePath = resolveAndVerifyPath(filename);
        return serveResource(filePath, filename, download);
    }

    public ResponseEntity<Resource> downloadSignedFile(String filename, long expires, String sig) {
        return downloadSignedFile(filename, expires, sig, false);
    }

    @GetMapping("/signed-url")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getSignedUrl(@RequestParam("filename") String filename, Authentication auth) {
        verifyOwnershipOrAdmin(filename, auth);
        String signedUrl = generateSignedUrl(filename, 30L * 24 * 3600);
        return ResponseEntity.ok(Map.of(
                "filename", filename,
                "signedUrl", signedUrl,
                "expiresInSeconds", 30L * 24 * 3600
        ));
    }

    /**
     * Read-only deliverable inspection endpoint: returns file metadata, integrity hash,
     * extracted document text, archive file tree (and optional entry text preview), or
     * executable/binary header analysis so a seeker can inspect without downloading before escrow release.
     */
    @GetMapping("/inspect/{filename:.+}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> inspectFile(@PathVariable String filename,
                                                           @RequestParam(value = "entry", required = false) String entry,
                                                           Authentication auth) {
        verifyOwnershipOrAdmin(filename, auth);
        Path filePath = resolveAndVerifyPath(filename);

        try {
            String originalName = getSafeOriginalName(filename);
            String ext = getFileExtension(originalName).toLowerCase();
            String contentType = Files.probeContentType(filePath);
            if (contentType == null) {
                contentType = detectContentTypeFromExtension(ext);
            }
            String fileType = determineFileTypeCategory(ext, contentType);
            long size = Files.size(filePath);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("filename", filename);
            result.put("originalName", originalName);
            result.put("extension", ext);
            result.put("contentType", contentType);
            result.put("fileType", fileType);
            result.put("size", size);
            result.put("sha256", computeSha256(filePath));

            // If user requested preview of a specific entry inside a ZIP/APK/JAR archive
            if (entry != null && !entry.isBlank() && Set.of("zip", "jar", "apk").contains(ext)) {
                Map<String, Object> entryPreview = readZipEntryText(filePath, entry);
                result.put("previewMode", "ARCHIVE_ENTRY");
                result.putAll(entryPreview);
                return ResponseEntity.ok(result);
            }

            if ("docx".equals(ext)) {
                String docxText = extractDocxText(filePath);
                result.put("previewMode", "DOCX");
                result.put("textContent", docxText);
                result.put("lineCount", docxText.isEmpty() ? 0 : docxText.split("\r?\n").length);
            } else if ("xlsx".equals(ext)) {
                String xlsxText = extractXlsxSummary(filePath);
                result.put("previewMode", "TEXT");
                result.put("textContent", xlsxText);
                result.put("lineCount", xlsxText.isEmpty() ? 0 : xlsxText.split("\r?\n").length);
            } else if (Set.of("txt", "csv", "md", "json", "xml", "yml", "yaml", "html", "htm", "css",
                    "js", "ts", "java", "py", "sql", "log", "rtf", "sh", "bat", "properties").contains(ext)
                    || contentType.startsWith("text/")) {
                Map<String, Object> textData = readTextPreview(filePath);
                result.put("previewMode", "TEXT");
                result.putAll(textData);
            } else if ("pdf".equals(ext)) {
                result.put("previewMode", "PDF");
                result.putAll(inspectPdfSummary(filePath));
            } else if (Set.of("zip", "jar", "apk").contains(ext)) {
                result.put("previewMode", "ARCHIVE");
                result.putAll(inspectZipArchive(filePath, ext));
            } else if ("EXECUTABLE".equals(fileType) || "ARCHIVE".equals(fileType)) {
                result.put("previewMode", "BINARY");
                result.putAll(inspectBinaryFile(filePath, ext));
            } else {
                // Unknown extension: try readable UTF-8 text first, else binary metadata
                Map<String, Object> fallback = inspectUnknownFile(filePath, ext);
                result.putAll(fallback);
            }

            return ResponseEntity.ok(result);
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to inspect file");
        }
    }

    public String generateSignedUrl(String filename, long ttlSeconds) {
        long expires = System.currentTimeMillis() + (ttlSeconds * 1000L);
        String signature = computeHmac(filename + ":" + expires);
        return "/api/v1/files/signed/" + filename + "?expires=" + expires + "&sig=" + signature;
    }

    public static boolean matchesMagicBytes(byte[] header, int length) {
        if (header == null || length < 4) return false;

        // JPEG: FF D8 FF
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return true;
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (length >= 8 &&
                (header[0] & 0xFF) == 0x89 && (header[1] & 0xFF) == 0x50 &&
                (header[2] & 0xFF) == 0x4E && (header[3] & 0xFF) == 0x47 &&
                (header[4] & 0xFF) == 0x0D && (header[5] & 0xFF) == 0x0A &&
                (header[6] & 0xFF) == 0x1A && (header[7] & 0xFF) == 0x0A) {
            return true;
        }
        // PDF: %PDF- (25 50 44 46)
        if ((header[0] & 0xFF) == 0x25 && (header[1] & 0xFF) == 0x50 &&
                (header[2] & 0xFF) == 0x44 && (header[3] & 0xFF) == 0x46) {
            return true;
        }
        // WebP: RIFF (bytes 0..3) and WEBP (bytes 8..11)
        if (length >= 12 &&
                header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F' &&
                header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return true;
        }
        // DOCX / ZIP: PK (50 4B 03 04)
        if ((header[0] & 0xFF) == 0x50 && (header[1] & 0xFF) == 0x4B &&
                (header[2] & 0xFF) == 0x03 && (header[3] & 0xFF) == 0x04) {
            return true;
        }
        return false;
    }

    private Path resolveAndVerifyPath(String filename) {
        Path filePath = uploadDir.resolve(filename).normalize();
        if (!filePath.startsWith(uploadDir)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
        }
        if (!Files.exists(filePath) && storedFileRepository != null) {
            try {
                Optional<StoredFile> dbFileOpt = storedFileRepository.findById(filename);
                if (dbFileOpt.isPresent()) {
                    Files.createDirectories(filePath.getParent());
                    Files.write(filePath, dbFileOpt.get().getFileData());
                }
            } catch (Exception e) {
                log.warn("Failed to restore file {} from PostgreSQL: {}", filename, e.getMessage());
            }
        }
        if (!Files.exists(filePath) && objectStorageService != null && objectStorageService.isS3Enabled()) {
            try {
                Optional<byte[]> s3Bytes = objectStorageService.downloadObject(filename);
                if (s3Bytes.isPresent()) {
                    Files.createDirectories(filePath.getParent());
                    Files.write(filePath, s3Bytes.get());
                }
            } catch (Exception e) {
                log.warn("Failed to restore file {} from S3/R2 storage: {}", filename, e.getMessage());
            }
        }
        if (!Files.exists(filePath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
        }
        return filePath;
    }

    private void scanUploadedFileForSafety(Path filePath, String ext, String mime) throws IOException {
        byte[] head = new byte[Math.min(4096, (int) Files.size(filePath))];
        try (InputStream is = Files.newInputStream(filePath)) {
            int read = is.read(head);
            if (read > 0 && ("png".equals(ext) || "jpg".equals(ext) || "jpeg".equals(ext) || "webp".equals(ext) || "pdf".equals(ext))) {
                String probe = new String(head, 0, read, StandardCharsets.ISO_8859_1).toLowerCase();
                if (probe.contains("<script") || probe.contains("<svg") && probe.contains("onload=")) {
                    Files.deleteIfExists(filePath);
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rejected potentially unsafe polyglot script payload inside upload.");
                }
            }
        }
        if ("zip".equals(ext)) {
            try (ZipFile zip = new ZipFile(filePath.toFile())) {
                int entries = 0;
                Enumeration<? extends ZipEntry> it = zip.entries();
                while (it.hasMoreElements()) {
                    it.nextElement();
                    if (++entries > 5000) {
                        Files.deleteIfExists(filePath);
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ZIP archive exceeds safe entry limit (5,000 files).");
                    }
                }
            } catch (ResponseStatusException rse) {
                throw rse;
            } catch (Exception ignored) {
            }
        }
    }

    private void verifyOwnershipOrAdmin(String filename, Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required to access documents");
        }

        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (isAdmin) {
            return;
        }

        // Deliverables and attachments are accessible by authenticated platform users (contract parties)
        if (filename.contains("__cat-DELIVERABLE__") || filename.contains("__cat-ATTACHMENT__") || filename.contains("__cat-GENERAL__")) {
            return;
        }

        AppUser user = userService.getOrCreateCurrentUser(auth);
        String expectedTag = "__u-" + user.getId().toString() + "__";
        if (filename.contains("__u-")) {
            if (!filename.contains(expectedTag)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: you do not have permission to view this document");
            }
        }
    }

    private ResponseEntity<Resource> serveResource(Path filePath, String filename) {
        return serveResource(filePath, filename, false);
    }

    private ResponseEntity<Resource> serveResource(Path filePath, String filename, boolean forceDownload) {
        try {
            Resource resource = new UrlResource(filePath.toUri());
            String contentType = Files.probeContentType(filePath);
            if (filename.toLowerCase().contains("voice-note") && filename.toLowerCase().endsWith(".webm")) {
                contentType = "audio/webm";
            } else if (contentType == null) {
                String ext = getFileExtension(filename).toLowerCase();
                contentType = detectContentTypeFromExtension(ext);
            }

            boolean isDownloadable = forceDownload
                    || filename.toLowerCase().endsWith(".exe")
                    || filename.toLowerCase().endsWith(".zip")
                    || filename.toLowerCase().endsWith(".rar")
                    || filename.toLowerCase().endsWith(".7z")
                    || filename.toLowerCase().endsWith(".apk")
                    || filename.toLowerCase().endsWith(".msi")
                    || filename.toLowerCase().endsWith(".bin")
                    || filename.toLowerCase().endsWith(".jar");
            String dispositionType = isDownloadable ? "attachment" : "inline";

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, dispositionType + "; filename=\"" + getSafeOriginalName(filename) + "\"")
                    .header("X-Content-Type-Options", "nosniff")
                    .header(HttpHeaders.CACHE_CONTROL, "private, max-age=86400")
                    .body(resource);
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not determine file type");
        }
    }

    private String getSafeOriginalName(String filename) {
        if (filename.contains("__")) {
            String[] parts = filename.split("__");
            return parts[parts.length - 1];
        }
        return filename;
    }

    private String getFileExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return (dot > 0 && dot < filename.length() - 1) ? filename.substring(dot + 1) : "";
    }

    private String detectContentTypeFromExtension(String ext) {
        return switch (ext.toLowerCase()) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            case "gif" -> "image/gif";
            case "svg" -> "image/svg+xml";
            case "mp4" -> "video/mp4";
            case "webm" -> "video/webm";
            case "mov" -> "video/quicktime";
            case "mkv" -> "video/x-matroska";
            case "avi" -> "video/x-msvideo";
            case "mp3" -> "audio/mpeg";
            case "wav" -> "audio/wav";
            case "ogg" -> "audio/ogg";
            case "m4a" -> "audio/mp4";
            case "aac" -> "audio/aac";
            case "pdf" -> "application/pdf";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "doc" -> "application/msword";
            case "txt" -> "text/plain";
            case "csv" -> "text/csv";
            case "md", "log", "properties" -> "text/plain";
            case "json" -> "application/json";
            case "xml" -> "application/xml";
            case "html", "htm" -> "text/html";
            case "css" -> "text/css";
            case "js", "ts", "java", "py", "sql", "yml", "yaml" -> "text/plain";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "exe", "msi" -> "application/x-msdownload";
            case "zip" -> "application/zip";
            case "rar" -> "application/x-rar-compressed";
            case "7z" -> "application/x-7z-compressed";
            case "apk" -> "application/vnd.android.package-archive";
            case "jar" -> "application/java-archive";
            default -> "application/octet-stream";
        };
    }

    private String determineFileTypeCategory(String extension, String contentType) {
        String lowerExt = extension.toLowerCase();
        String lowerMime = contentType != null ? contentType.toLowerCase() : "";

        if (lowerMime.startsWith("image/") || Set.of("jpg", "jpeg", "png", "webp", "gif", "svg", "bmp").contains(lowerExt)) {
            return "IMAGE";
        }
        if (lowerMime.startsWith("video/") || Set.of("mp4", "webm", "mov", "mkv", "avi", "3gp").contains(lowerExt)) {
            return "VIDEO";
        }
        if (lowerMime.startsWith("audio/") || Set.of("mp3", "wav", "ogg", "m4a", "aac", "flac").contains(lowerExt)) {
            return "AUDIO";
        }
        if (lowerExt.equals("pdf") || lowerMime.contains("pdf")) {
            return "PDF";
        }
        if (Set.of("doc", "docx", "txt", "csv", "xlsx", "xls", "pptx", "rtf", "md",
                "json", "xml", "yml", "yaml", "html", "htm", "css", "js", "ts", "java", "py", "sql", "log", "properties")
                .contains(lowerExt) || lowerMime.contains("word") || lowerMime.contains("text")) {
            return "DOCUMENT";
        }
        if (Set.of("exe", "msi", "apk", "bin", "dmg", "jar").contains(lowerExt)) {
            return "EXECUTABLE";
        }
        if (Set.of("zip", "rar", "7z", "tar", "gz", "tgz").contains(lowerExt)) {
            return "ARCHIVE";
        }
        return "FILE";
    }

    private String computeSha256(Path filePath) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream is = Files.newInputStream(filePath)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = is.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) {
            return "";
        }
    }

    private Map<String, Object> readTextPreview(Path filePath) throws IOException {
        final int maxBytes = 150_000;
        long totalSize = Files.size(filePath);
        byte[] bytes;
        try (InputStream is = Files.newInputStream(filePath)) {
            bytes = is.readNBytes(maxBytes);
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        int lines = text.isEmpty() ? 0 : text.split("\r?\n").length;
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("textContent", text);
        map.put("lineCount", lines);
        map.put("truncated", totalSize > maxBytes);
        return map;
    }

    private String extractDocxText(Path filePath) {
        StringBuilder sb = new StringBuilder();
        try (ZipFile zipFile = new ZipFile(filePath.toFile())) {
            ZipEntry docEntry = zipFile.getEntry("word/document.xml");
            if (docEntry == null) {
                return "Unable to locate document body in this Word file.";
            }
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            try (InputStream is = zipFile.getInputStream(docEntry)) {
                Document doc = builder.parse(is);
                NodeList paragraphs = doc.getElementsByTagNameNS("*", "p");
                for (int i = 0; i < paragraphs.getLength(); i++) {
                    String pText = paragraphs.item(i).getTextContent();
                    if (pText != null && !pText.isBlank()) {
                        sb.append(pText.trim()).append("\n\n");
                    }
                }
            }
        } catch (Exception e) {
            return "Could not extract Word document preview: " + e.getMessage();
        }
        String output = sb.toString().trim();
        return output.isEmpty() ? "(Document appears empty or contains only embedded images)" : output;
    }

    private String extractXlsxSummary(Path filePath) {
        StringBuilder sb = new StringBuilder();
        try (ZipFile zipFile = new ZipFile(filePath.toFile())) {
            List<String> sheetNames = new ArrayList<>();
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry ze = entries.nextElement();
                if (ze.getName().startsWith("xl/worksheets/sheet")) {
                    sheetNames.add(ze.getName().replace("xl/worksheets/", ""));
                }
            }
            sb.append("Spreadsheet Worksheets (").append(sheetNames.size()).append("): ")
              .append(String.join(", ", sheetNames)).append("\n\n");

            ZipEntry shared = zipFile.getEntry("xl/sharedStrings.xml");
            if (shared != null) {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                factory.setNamespaceAware(true);
                try (InputStream is = zipFile.getInputStream(shared)) {
                    Document doc = factory.newDocumentBuilder().parse(is);
                    NodeList items = doc.getElementsByTagNameNS("*", "t");
                    sb.append("Extracted Cell Values (Preview):\n");
                    int count = Math.min(items.getLength(), 200);
                    for (int i = 0; i < count; i++) {
                        String val = items.item(i).getTextContent();
                        if (val != null && !val.isBlank()) {
                            sb.append("• ").append(val.trim()).append("\n");
                        }
                    }
                }
            }
        } catch (Exception e) {
            return "Spreadsheet package detected. Preview details unavailable: " + e.getMessage();
        }
        return sb.toString().trim();
    }

    private Map<String, Object> inspectZipArchive(Path filePath, String ext) {
        List<Map<String, Object>> entryList = new ArrayList<>();
        int totalFiles = 0;
        int totalDirs = 0;
        long totalUncompressed = 0;
        boolean hasAndroidManifest = false;
        boolean hasDex = false;

        try (ZipFile zipFile = new ZipFile(filePath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry ze = entries.nextElement();
                if (ze.isDirectory()) {
                    totalDirs++;
                } else {
                    totalFiles++;
                    if (ze.getSize() > 0) {
                        totalUncompressed += ze.getSize();
                    }
                }
                if ("AndroidManifest.xml".equals(ze.getName())) hasAndroidManifest = true;
                if (ze.getName().endsWith(".dex")) hasDex = true;

                if (entryList.size() < 300) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", ze.getName());
                    row.put("directory", ze.isDirectory());
                    row.put("size", ze.getSize());
                    row.put("compressedSize", ze.getCompressedSize());
                    row.put("previewable", !ze.isDirectory() && isTextInspectableEntry(ze.getName()));
                    entryList.add(row);
                }
            }
        } catch (Exception e) {
            return Map.of(
                    "formatLabel", ext.toUpperCase() + " Archive",
                    "entries", List.of(),
                    "entryError", "Archive index could not be read: " + e.getMessage()
            );
        }

        String formatLabel = "apk".equals(ext)
                ? (hasAndroidManifest ? "Android Application Package (.apk) — Verified Manifest" + (hasDex ? " & Bytecode" : "") : "Android APK Package")
                : ("jar".equals(ext) ? "Java Archive (.jar)" : "ZIP Compressed Code / File Archive");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("formatLabel", formatLabel);
        out.put("totalFiles", totalFiles);
        out.put("totalDirectories", totalDirs);
        out.put("totalUncompressedSize", totalUncompressed);
        out.put("entries", entryList);
        return out;
    }

    private Map<String, Object> readZipEntryText(Path filePath, String entryName) {
        try (ZipFile zipFile = new ZipFile(filePath.toFile())) {
            ZipEntry ze = zipFile.getEntry(entryName);
            if (ze == null || ze.isDirectory()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archive entry not found");
            }
            if (!isTextInspectableEntry(entryName)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected entry is a binary file and cannot be rendered as text");
            }
            final int maxBytes = 100_000;
            try (InputStream is = zipFile.getInputStream(ze)) {
                byte[] bytes = is.readNBytes(maxBytes);
                String text = new String(bytes, StandardCharsets.UTF_8);
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("entryName", entryName);
                out.put("textContent", text);
                out.put("lineCount", text.isEmpty() ? 0 : text.split("\r?\n").length);
                out.put("truncated", ze.getSize() > maxBytes);
                return out;
            }
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read archive entry");
        }
    }

    private boolean isTextInspectableEntry(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".json")
                || lower.endsWith(".xml") || lower.endsWith(".yml") || lower.endsWith(".yaml")
                || lower.endsWith(".html") || lower.endsWith(".htm") || lower.endsWith(".css")
                || lower.endsWith(".scss") || lower.endsWith(".js") || lower.endsWith(".ts")
                || lower.endsWith(".jsx") || lower.endsWith(".tsx") || lower.endsWith(".java")
                || lower.endsWith(".kt") || lower.endsWith(".py") || lower.endsWith(".sql")
                || lower.endsWith(".csv") || lower.endsWith(".properties") || lower.endsWith(".gradle")
                || lower.endsWith(".sh") || lower.endsWith(".env.example") || lower.endsWith(".gitignore");
    }

    private Map<String, Object> inspectPdfSummary(Path filePath) throws IOException {
        byte[] bytes;
        try (InputStream is = Files.newInputStream(filePath)) {
            bytes = is.readNBytes(512_000);
        }
        String raw = new String(bytes, StandardCharsets.ISO_8859_1);
        String pdfVersion = raw.startsWith("%PDF-") && raw.length() >= 8 ? raw.substring(1, 8) : "PDF";

        int pageCount = 0;
        int idx = 0;
        while ((idx = raw.indexOf("/Type /Page", idx)) != -1) {
            // Exclude /Type /Pages
            if (idx + 11 >= raw.length() || raw.charAt(idx + 11) != 's') {
                pageCount++;
            }
            idx += 11;
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("formatLabel", pdfVersion + " Document");
        out.put("estimatedPages", pageCount > 0 ? pageCount : null);
        return out;
    }

    private Map<String, Object> inspectBinaryFile(Path filePath, String ext) throws IOException {
        byte[] sample;
        try (InputStream is = Files.newInputStream(filePath)) {
            sample = is.readNBytes(262_144);
        }
        String formatLabel = detectBinaryArchitecture(sample, ext);
        String hexPreview = formatHexHeader(sample, 64);
        List<String> extractedStrings = extractReadableStrings(sample, 6, 40);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("formatLabel", formatLabel);
        out.put("hexHeader", hexPreview);
        out.put("extractedStrings", extractedStrings);
        return out;
    }

    private Map<String, Object> inspectUnknownFile(Path filePath, String ext) throws IOException {
        byte[] sample;
        try (InputStream is = Files.newInputStream(filePath)) {
            sample = is.readNBytes(16_384);
        }
        int printable = 0;
        for (byte b : sample) {
            int u = b & 0xFF;
            if ((u >= 32 && u <= 126) || u == '\n' || u == '\r' || u == '\t') {
                printable++;
            }
        }
        if (sample.length > 0 && (double) printable / sample.length > 0.85) {
            Map<String, Object> textMap = readTextPreview(filePath);
            textMap.put("previewMode", "TEXT");
            return textMap;
        }
        Map<String, Object> binMap = inspectBinaryFile(filePath, ext);
        binMap.put("previewMode", "BINARY");
        return binMap;
    }

    private String detectBinaryArchitecture(byte[] data, String ext) {
        if (data.length >= 2 && data[0] == 'M' && data[1] == 'Z') {
            if (data.length >= 0x40) {
                int peOffset = (data[0x3C] & 0xFF) | ((data[0x3D] & 0xFF) << 8);
                if (peOffset > 0 && peOffset + 25 < data.length
                        && data[peOffset] == 'P' && data[peOffset + 1] == 'E') {
                    int machine = (data[peOffset + 4] & 0xFF) | ((data[peOffset + 5] & 0xFF) << 8);
                    if (machine == 0x8664) return "Windows PE64 Executable (x64 Binary)";
                    if (machine == 0x014C) return "Windows PE32 Executable (x86 Binary)";
                    if (machine == 0xAA64) return "Windows ARM64 Executable";
                    return "Windows PE Executable";
                }
            }
            return "Windows / DOS Executable (.exe)";
        }
        if (data.length >= 4 && (data[0] & 0xFF) == 0x7F && data[1] == 'E' && data[2] == 'L' && data[3] == 'F') {
            return data.length > 4 && data[4] == 2 ? "Linux ELF 64-bit Binary" : "Linux ELF 32-bit Binary";
        }
        if (data.length >= 4 && data[0] == 'R' && data[1] == 'a' && data[2] == 'r' && data[3] == '!') {
            return "RAR Compressed Archive";
        }
        if (data.length >= 6 && data[0] == '7' && data[1] == 'z' && (data[2] & 0xFF) == 0xBC) {
            return "7-Zip Compressed Archive (.7z)";
        }
        if (data.length >= 4 && data[0] == 'P' && data[1] == 'K' && data[2] == 3 && data[3] == 4) {
            return "ZIP-Structured Package (." + ext + ")";
        }
        return (ext.isEmpty() ? "Binary" : ext.toUpperCase()) + " Deliverable File";
    }

    private String formatHexHeader(byte[] data, int maxLen) {
        int len = Math.min(data.length, maxLen);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            if (i > 0 && i % 16 == 0) sb.append("\n");
            sb.append(String.format("%02X ", data[i] & 0xFF));
        }
        return sb.toString().trim();
    }

    private List<String> extractReadableStrings(byte[] data, int minLength, int maxCount) {
        List<String> strings = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        Set<String> seen = new LinkedHashSet<>();
        for (byte b : data) {
            int c = b & 0xFF;
            if (c >= 32 && c <= 126) {
                current.append((char) c);
            } else {
                if (current.length() >= minLength) {
                    String s = current.toString().trim();
                    if (s.length() >= minLength && !seen.contains(s) && s.matches(".*[a-zA-Z]{3,}.*")) {
                        seen.add(s);
                        strings.add(s.length() > 120 ? s.substring(0, 120) + "..." : s);
                        if (strings.size() >= maxCount) break;
                    }
                }
                current.setLength(0);
            }
        }
        return strings;
    }

    private String computeHmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("HMAC computation failed", e);
        }
    }
}
