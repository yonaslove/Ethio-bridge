package com.ethiobridge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Translates marketplace chat messages between English (en), Amharic (am), Tigrigna (ti), and Afaan Oromoo (om).
 * Uses Google Gemini when configured, backed by an offline multilingual Ethiopian workplace phrase/dictionary translator.
 */
@Service
public class TranslationService {

    private static final Logger log = LoggerFactory.getLogger(TranslationService.class);
    private static final Set<String> SUPPORTED_LANGS = Set.of("en", "am", "ti", "om");

    private static final List<Map<String, String>> PHRASEBOOK = List.of(
            Map.of("en", "Hello", "am", "ሰላም", "ti", "ሰላም", "om", "Akkam"),
            Map.of("en", "Good morning", "am", "እንደምን አደሩ", "ti", "ከመይ ሓዲርኩም", "om", "Akkam bultan"),
            Map.of("en", "Thank you", "am", "አመሰግናለሁ", "ti", "የቐንየለይ", "om", "Galatoomaa"),
            Map.of("en", "Please send the details", "am", "እባክዎን ዝርዝሩን ይላኩ", "ti", "በጃኹም ዝርዝር ስደዱለይ", "om", "Maaloo bal'ina isaa ergaa"),
            Map.of("en", "How much is the price?", "am", "ዋጋው ስንት ነው?", "ti", "ዋግኡ ክንደይ እዩ?", "om", "Gatiin isaa meeqa?"),
            Map.of("en", "I have completed the work", "am", "ስራውን አጠናቅቄያለሁ", "ti", "ነቲ ስራሕ ወዲአዮ ኣለኹ", "om", "Hojicha xumureera"),
            Map.of("en", "Please fund the escrow milestone", "am", "እባክዎን የእስክሮው ክፍያ ያስቀምጡ", "ti", "በጃኹም ናይ ኢስክሮው ክፍሊት ኣቐምጡ", "om", "Maaloo kaffaltii escrow kaa'aa"),
            Map.of("en", "Can we schedule a video interview?", "am", "የቪዲዮ ቃለ-መጠይቅ ማድረግ እንችላለን?", "ti", "ናይ ቪድዮ ቃለ-መሕተት ክንገብር ንኽእል ዶ?", "om", "Gaaffii fi deebii viidiyoo qabachuu dandeenyaa?"),
            Map.of("en", "When can you start?", "am", "መቼ መጀመር ይችላሉ?", "ti", "መዓስ ክትጅምር ትኽእል?", "om", "Yoom jalqabuu dandeessa?"),
            Map.of("en", "I am ready to start today", "am", "ዛሬ ለመጀመር ዝግጁ ነኝ", "ti", "ሎሚ ንምጅማር ድሉው እየ", "om", "Har'a jalqabuuf qophii dha"),
            Map.of("en", "Yes", "am", "አዎ", "ti", "እወ", "om", "Eeyyee"),
            Map.of("en", "Okay", "am", "እሺ", "ti", "ሕራይ", "om", "Tole")
    );

    @Value("${GEMINI_API_KEY:}")
    private String geminiApiKey;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    public Map<String, Object> translate(String text, String targetLang) {
        String cleanText = text != null ? text.trim() : "";
        String lang = (targetLang != null && SUPPORTED_LANGS.contains(targetLang.toLowerCase()))
                ? targetLang.toLowerCase() : "en";

        if (cleanText.isEmpty()) {
            return Map.of("translatedText", "", "targetLang", lang, "provider", "EMPTY");
        }

        // Exact or partial curated Ethiopian phrasebook match (works instantaneously offline & in tests)
        for (Map<String, String> entry : PHRASEBOOK) {
            for (String srcKey : SUPPORTED_LANGS) {
                String candidate = entry.get(srcKey);
                if (candidate != null && candidate.equalsIgnoreCase(cleanText)) {
                    return Map.of(
                            "translatedText", entry.getOrDefault(lang, cleanText),
                            "targetLang", lang,
                            "detectedSource", srcKey,
                            "provider", "PHRASEBOOK"
                    );
                }
            }
        }

        String apiKey = (geminiApiKey != null && !geminiApiKey.isBlank()) ? geminiApiKey.trim() : System.getenv("GEMINI_API_KEY");
        if (apiKey != null && !apiKey.isBlank()) {
            String aiTranslated = callGeminiTranslate(cleanText, lang, apiKey);
            if (aiTranslated != null && !aiTranslated.isBlank()) {
                return Map.of(
                        "translatedText", aiTranslated,
                        "targetLang", lang,
                        "provider", "GEMINI_AI"
                );
            }
        }

        String tokenTranslated = translateByWordGlossary(cleanText, lang);
        return Map.of(
                "translatedText", tokenTranslated,
                "targetLang", lang,
                "provider", "GLOSSARY_FALLBACK"
        );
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
