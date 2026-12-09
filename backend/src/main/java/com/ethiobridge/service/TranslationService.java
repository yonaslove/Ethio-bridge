package com.ethiobridge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Translates marketplace chat messages between English (en), Amharic (am), Tigrigna (ti), and Afaan Oromoo (om).
 * Pipeline:
 * 1. Curated Ethiopian workplace phrasebook (instant, offline-safe)
 * 2. Google Gemini AI (when GEMINI_API_KEY is configured)
 * 3. Public machine translation endpoint for arbitrary free-form messages
 * 4. Offline word/phrase glossary replacement fallback
 */
@Service
public class TranslationService {

    private static final Logger log = LoggerFactory.getLogger(TranslationService.class);
    private static final Set<String> SUPPORTED_LANGS = Set.of("en", "am", "ti", "om");
    private static final int MAX_CACHE_SIZE = 500;

    private static final List<Map<String, String>> PHRASEBOOK = List.of(
            Map.of("en", "Hello", "am", "ሰላም", "ti", "ሰላም", "om", "Akkam"),
            Map.of("en", "Hi", "am", "ሰላም", "ti", "ሰላም", "om", "Akkam"),
            Map.of("en", "How are you?", "am", "እንዴት ነዎት?", "ti", "ከመይ ኣለኻ?", "om", "Akkam jirta?"),
            Map.of("en", "I am fine", "am", "ደህና ነኝ", "ti", "ጽቡቕ ኣለኹ", "om", "Ani nagaa dha"),
            Map.of("en", "Good morning", "am", "እንደምን አደሩ", "ti", "ከመይ ሓዲርኩም", "om", "Akkam bultan"),
            Map.of("en", "Good afternoon", "am", "እንደምን ዋሉ", "ti", "ከመይ ውዒልኩም", "om", "Akkam ooltan"),
            Map.of("en", "Good evening", "am", "እንደምን አመሹ", "ti", "ከመይ ኣምሲኹም", "om", "Akkam galgaltan"),
            Map.of("en", "Thank you", "am", "አመሰግናለሁ", "ti", "የቐንየለይ", "om", "Galatoomaa"),
            Map.of("en", "Thank you very much", "am", "በጣም አመሰግናለሁ", "ti", "ብጣዕሚ የቐንየለይ", "om", "Baay'ee galatoomaa"),
            Map.of("en", "Sorry", "am", "ይቅርታ", "ti", "ይቕረታ", "om", "Dhiifama"),
            Map.of("en", "Please", "am", "እባክዎን", "ti", "በጃኹም", "om", "Maaloo"),
            Map.of("en", "Please send the details", "am", "እባክዎን ዝርዝሩን ይላኩ", "ti", "በጃኹም ዝርዝር ስደዱለይ", "om", "Maaloo bal'ina isaa ergaa"),
            Map.of("en", "How much is the price?", "am", "ዋጋው ስንት ነው?", "ti", "ዋግኡ ክንደይ እዩ?", "om", "Gatiin isaa meeqa?"),
            Map.of("en", "I have completed the work", "am", "ስራውን አጠናቅቄያለሁ", "ti", "ነቲ ስራሕ ወዲአዮ ኣለኹ", "om", "Hojicha xumureera"),
            Map.of("en", "Please fund the escrow milestone", "am", "እባክዎን የእስክሮው ክፍያ ያስቀምጡ", "ti", "በጃኹም ናይ ኢስክሮው ክፍሊት ኣቐምጡ", "om", "Maaloo kaffaltii escrow kaa'aa"),
            Map.of("en", "Can we schedule a video interview?", "am", "የቪዲዮ ቃለ-መጠይቅ ማድረግ እንችላለን?", "ti", "ናይ ቪድዮ ቃለ-መሕተት ክንገብር ንኽእል ዶ?", "om", "Gaaffii fi deebii viidiyoo qabachuu dandeenyaa?"),
            Map.of("en", "When can you start?", "am", "መቼ መጀመር ይችላሉ?", "ti", "መዓስ ክትጅምር ትኽእል?", "om", "Yoom jalqabuu dandeessa?"),
            Map.of("en", "I am ready to start today", "am", "ዛሬ ለመጀመር ዝግጁ ነኝ", "ti", "ሎሚ ንምጅማር ድሉው እየ", "om", "Har'a jalqabuuf qophii dha"),
            Map.of("en", "I will send it tomorrow", "am", "ነገ እልከዋለሁ", "ti", "ጽባሕ ክሰዶ እየ", "om", "Boru nan erga"),
            Map.of("en", "Yes", "am", "አዎ", "ti", "እወ", "om", "Eeyyee"),
            Map.of("en", "No", "am", "አይ", "ti", "ኣይፋል", "om", "Lakki"),
            Map.of("en", "Okay", "am", "እሺ", "ti", "ሕራይ", "om", "Tole")
    );

    @Value("${GEMINI_API_KEY:}")
    private String geminiApiKey;

    @Value("${app.translation.external-enabled:true}")
    private boolean externalTranslationEnabled = true;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    private final Map<String, Map<String, String>> cache = new ConcurrentHashMap<>();

    public void setExternalTranslationEnabled(boolean externalTranslationEnabled) {
        this.externalTranslationEnabled = externalTranslationEnabled;
    }

    public Map<String, Object> translate(String text, String targetLang) {
        String cleanText = text != null ? text.trim() : "";
        String lang = (targetLang != null && SUPPORTED_LANGS.contains(targetLang.toLowerCase(Locale.ROOT)))
                ? targetLang.toLowerCase(Locale.ROOT) : "en";

        if (cleanText.isEmpty()) {
            return Map.of("translatedText", "", "targetLang", lang, "provider", "EMPTY");
        }

        // 1. Exact or punctuation-normalized curated Ethiopian phrasebook match
        String strippedText = stripTrailingPunctuation(cleanText);
        for (Map<String, String> entry : PHRASEBOOK) {
            for (String srcKey : SUPPORTED_LANGS) {
                String candidate = entry.get(srcKey);
                if (candidate != null && (candidate.equalsIgnoreCase(cleanText)
                        || stripTrailingPunctuation(candidate).equalsIgnoreCase(strippedText))) {
                    return Map.of(
                            "translatedText", entry.getOrDefault(lang, cleanText),
                            "targetLang", lang,
                            "detectedSource", srcKey,
                            "provider", "PHRASEBOOK"
                    );
                }
            }
        }

        // Check short in-memory translation cache
        String cacheKey = lang + "::" + cleanText;
        Map<String, String> cached = cache.get(cacheKey);
        if (cached != null) {
            return Map.of(
                    "translatedText", cached.get("text"),
                    "targetLang", lang,
                    "provider", cached.get("provider")
            );
        }

        // 2. Gemini AI translation when GEMINI_API_KEY is configured
        String apiKey = (geminiApiKey != null && !geminiApiKey.isBlank()) ? geminiApiKey.trim() : System.getenv("GEMINI_API_KEY");
        if (apiKey != null && !apiKey.isBlank()) {
            String aiTranslated = callGeminiTranslate(cleanText, lang, apiKey);
            if (aiTranslated != null && !aiTranslated.isBlank()) {
                putInCache(cacheKey, aiTranslated, "GEMINI_AI");
                return Map.of(
                        "translatedText", aiTranslated,
                        "targetLang", lang,
                        "provider", "GEMINI_AI"
                );
            }
        }

        // 3. Free public neural machine translation for arbitrary text (en, am, ti, om)
        if (externalTranslationEnabled) {
            String publicTranslated = callPublicTranslate(cleanText, lang);
            if (publicTranslated != null && !publicTranslated.isBlank()) {
                putInCache(cacheKey, publicTranslated, "NEURAL_MT");
                return Map.of(
                        "translatedText", publicTranslated,
                        "targetLang", lang,
                        "provider", "NEURAL_MT"
                );
            }
        }

        // 4. Offline phrase/word glossary replacement fallback
        String tokenTranslated = translateByWordGlossary(cleanText, lang);
        return Map.of(
                "translatedText", tokenTranslated,
                "targetLang", lang,
                "provider", "GLOSSARY_FALLBACK"
        );
    }

    private void putInCache(String key, String text, String provider) {
        if (cache.size() >= MAX_CACHE_SIZE) {
            cache.clear();
        }
        cache.put(key, Map.of("text", text, "provider", provider));
    }

    private String stripTrailingPunctuation(String s) {
        return s.replaceAll("[?!.,:;።፧]+$", "").trim();
    }

    private String callPublicTranslate(String text, String targetLang) {
        try {
            String encoded = URLEncoder.encode(text, StandardCharsets.UTF_8);
            String url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl="
                    + targetLang + "&dt=t&q=" + encoded;
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();

            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                return parsePublicTranslateResponse(res.body());
            }
        } catch (Exception ex) {
            log.debug("Public translation request skipped: {}", ex.getMessage());
        }
        return null;
    }

    String parsePublicTranslateResponse(String jsonBody) {
        if (jsonBody == null || jsonBody.isBlank()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(jsonBody);
            JsonNode segments = root.get(0);
            if (segments != null && segments.isArray()) {
                StringBuilder sb = new StringBuilder();
                for (JsonNode seg : segments) {
                    if (seg.isArray() && !seg.isEmpty() && !seg.get(0).isNull()) {
                        sb.append(seg.get(0).asText(""));
                    }
                }
                String combined = sb.toString().trim();
                return combined.isEmpty() ? null : combined;
            }
        } catch (Exception ex) {
            log.debug("Failed to parse public translation response: {}", ex.getMessage());
        }
        return null;
    }

    private String callGeminiTranslate(String text, String targetLang, String apiKey) {
        String langName = switch (targetLang) {
            case "am" -> "Amharic (አማርኛ)";
            case "ti" -> "Tigrigna (ትግርኛ)";
            case "om" -> "Afaan Oromoo";
            default -> "English";
        };
        try {
            String prompt = "Translate the following workplace chat message accurately into " + langName
                    + ". Return ONLY the translated text with no quotes or explanation:\n\n" + text;
            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
            );
            String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + apiKey;
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(res.body());
                JsonNode cand = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
                if (!cand.isMissingNode()) {
                    return cand.asText().trim();
                }
            }
        } catch (Exception ex) {
            log.debug("Gemini translation skipped: {}", ex.getMessage());
        }
        return null;
    }

    private String translateByWordGlossary(String text, String targetLang) {
        String replaced = text;
        for (Map<String, String> entry : PHRASEBOOK) {
            for (String src : SUPPORTED_LANGS) {
                if (src.equals(targetLang)) continue;
                String phrase = entry.get(src);
                String target = entry.get(targetLang);
                if (phrase != null && target != null && phrase.length() >= 3) {
                    replaced = replaced.replaceAll("(?i)" + java.util.regex.Pattern.quote(phrase), target);
                }
            }
        }
        return replaced;
    }
}
