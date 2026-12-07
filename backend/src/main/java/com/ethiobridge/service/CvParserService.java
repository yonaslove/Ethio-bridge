package com.ethiobridge.service;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.Skill;
import com.ethiobridge.repository.SkillRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CvParserService {

    private static final Logger log = LoggerFactory.getLogger(CvParserService.class);

    private final SkillRepository skillRepository;
    private final ObjectMapper objectMapper;
    private final VerificationService verificationService;

    @Value("${app.cv-ai.service-url:https://natural-language-processing-resume-ai.onrender.com}")
    private String cvAiServiceUrl;

    @Value("${app.cv-ai.timeout-ms:15000}")
    private int timeoutMs;

    public CvParserService(SkillRepository skillRepository,
                           ObjectMapper objectMapper,
                           VerificationService verificationService) {
        this.skillRepository = skillRepository;
        this.objectMapper = objectMapper;
        this.verificationService = verificationService;
    }

    public Map<String, Object> parseCvFile(byte[] fileBytes, String filename, String jobDescription) {
        return parseCvFile(fileBytes, filename, jobDescription, null);
    }

    public Map<String, Object> parseCvFile(byte[] fileBytes, String filename, String jobDescription, AppUser user) {
        String extractedText = extractPlainTextFromBytes(fileBytes, filename);
        // First attempt calling the external NLP Resume AI model
        Map<String, Object> aiResult = callExternalResumeAi(fileBytes, filename, jobDescription);
        Map<String, Object> result;
        if (aiResult != null && !aiResult.isEmpty()) {
            result = aiResult;
            if (!result.containsKey("rawText") || result.get("rawText") == null) {
                result.put("rawText", extractedText);
            }
        } else {
            // Fallback to internal extractor if external AI model is offline or waking up
            result = internalParseCvText(extractedText);
        }

        enrichWithMultiCriteriaValidation(result, extractedText, filename, user);
        return result;
    }

    public Map<String, Object> parseCvText(String rawText) {
        return parseCvText(rawText, null, null);
    }

    public Map<String, Object> parseCvText(String rawText, AppUser user) {
        return parseCvText(rawText, null, user);
    }

    public Map<String, Object> parseCvText(String rawText, String filename, AppUser user) {
        Map<String, Object> extracted = internalParseCvText(rawText);
        enrichWithMultiCriteriaValidation(extracted, rawText, filename, user);
        return extracted;
    }

    public Map<String, Object> callExternalResumeAi(byte[] fileBytes, String filename, String jobDescription) {
        if (fileBytes == null || fileBytes.length == 0) {
            return null;
        }
        try {
            String boundary = "----EthioBridgeBoundary" + UUID.randomUUID().toString().replace("-", "");
            String safeName = (filename != null && !filename.isBlank()) ? filename : "resume.pdf";
            String safeJd = (jobDescription != null && !jobDescription.isBlank()) ? jobDescription : "Software engineering, trade skills, and professional services in Ethiopia";

            byte[] header = ("--" + boundary + "\r\n" +
                    "Content-Disposition: form-data; name=\"resume\"; filename=\"" + safeName + "\"\r\n" +
                    "Content-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8);

            byte[] middle = ("\r\n--" + boundary + "\r\n" +
                    "Content-Disposition: form-data; name=\"job_description\"\r\n\r\n" +
                    safeJd + "\r\n").getBytes(StandardCharsets.UTF_8);

            byte[] footer = ("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);

            byte[] body = new byte[header.length + fileBytes.length + middle.length + footer.length];
            System.arraycopy(header, 0, body, 0, header.length);
            System.arraycopy(fileBytes, 0, body, header.length, fileBytes.length);
            System.arraycopy(middle, 0, body, header.length + fileBytes.length, middle.length);
            System.arraycopy(footer, 0, body, header.length + fileBytes.length + middle.length, footer.length);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(Math.min(timeoutMs, 10000)))
                    .build();

            String targetUrl = cvAiServiceUrl.replaceAll("/+$", "") + "/analyze";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();

            log.info("Dispatching CV to external NLP Resume AI scanner: {}", targetUrl);
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                Map<String, Object> respMap = objectMapper.readValue(response.body(), new TypeReference<>() {});
                return transformAiResponse(respMap, safeName);
            } else {
                log.warn("External Resume AI returned non-200 code: {} - {}", response.statusCode(), response.body());
            }
        } catch (Exception e) {
            log.warn("External Resume AI scanner invocation encountered issue: {}. Using native NLP parsing.", e.getMessage());
        }
        return null;
    }

    private Map<String, Object> transformAiResponse(Map<String, Object> rawAi, String filename) {
        Map<String, Object> result = new HashMap<>();
        result.put("source", "NLP_RESUME_AI");
        result.put("filename", rawAi.getOrDefault("filename", filename));
        result.put("category", rawAi.get("category"));
        result.put("score", rawAi.get("score"));
        result.put("summary", rawAi.get("summary"));
        result.put("report_url", rawAi.get("report_url"));

        // Extract contact info
        Object contactObj = rawAi.get("contact");
        if (contactObj instanceof Map<?, ?> contactMap) {
            result.put("email", contactMap.get("email"));
            result.put("phone", contactMap.get("phone"));
        }

        // Years experience
        Object expObj = rawAi.get("experience");
        if (expObj instanceof Number n) {
            result.put("yearsExperience", n.intValue());
        } else if (expObj instanceof String s) {
            try {
                result.put("yearsExperience", Integer.parseInt(s.replaceAll("[^0-9]", "")));
            } catch (Exception ignored) {
                result.put("yearsExperience", 3);
            }
        } else {
            result.put("yearsExperience", 2);
        }

        // Skills matched and catalog correlation
        List<Skill> catalog = skillRepository.findAll();
        List<Map<String, Object>> detectedSkills = new ArrayList<>();
        Set<String> aiSkillTokens = new HashSet<>();

        Object skillsObj = rawAi.get("skills");
        if (skillsObj instanceof List<?> list) {
            for (Object skItem : list) {
                if (skItem != null) {
                    aiSkillTokens.add(skItem.toString().toLowerCase().trim());
                }
            }
        }

        for (Skill sk : catalog) {
            String skName = sk.getName().toLowerCase();
            if (aiSkillTokens.contains(skName) || aiSkillTokens.stream().anyMatch(t -> t.contains(skName) || skName.contains(t))) {
                detectedSkills.add(Map.of(
                        "skillId", sk.getId(),
                        "skillName", sk.getName(),
                        "skillSlug", sk.getSlug(),
                        "category", sk.getCategory() != null ? sk.getCategory().name() : "TECH"
                ));
            }
        }

        result.put("skills", detectedSkills);
        result.put("aiRawSkills", rawAi.get("skills"));
        result.put("missingSkills", rawAi.get("missing_skills"));
        return result;
    }

    public static String extractPlainTextFromBytes(byte[] bytes, String filename) {
        if (bytes == null || bytes.length == 0) return "";
        try {
            if (filename != null && (filename.endsWith(".txt") || filename.endsWith(".csv"))) {
                return new String(bytes, StandardCharsets.UTF_8);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                if ((b >= 32 && b <= 126) || b == 10 || b == 13 || b == 9) {
                    sb.append((char) b);
                } else if (sb.length() > 0 && sb.charAt(sb.length() - 1) != ' ') {
                    sb.append(' ');
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private Map<String, Object> internalParseCvText(String rawText) {
        Map<String, Object> extracted = new HashMap<>();

        if (rawText == null || rawText.isBlank()) {
            extracted.put("skills", Collections.emptyList());
            extracted.put("phone", null);
            extracted.put("email", null);
            extracted.put("yearsExperience", 1);
            return extracted;
        }

        // 1. Email extraction
        Pattern emailPattern = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}");
        Matcher emailMatcher = emailPattern.matcher(rawText);
        if (emailMatcher.find()) {
            extracted.put("email", emailMatcher.group());
        }

        // 2. Ethiopian Phone extraction
        Pattern phonePattern = Pattern.compile("(?:\\+251|0)?[79]\\d{8}");
        Matcher phoneMatcher = phonePattern.matcher(rawText);
        if (phoneMatcher.find()) {
            extracted.put("phone", phoneMatcher.group());
        }

        // 3. Years of experience estimation
        Pattern expPattern = Pattern.compile("(\\d+)\\+?\\s*(?:years?|yrs?)(?:\\s+of)?\\s+experience", Pattern.CASE_INSENSITIVE);
        Matcher expMatcher = expPattern.matcher(rawText);
        if (expMatcher.find()) {
            try {
                extracted.put("yearsExperience", Integer.parseInt(expMatcher.group(1)));
            } catch (Exception ignored) {
                extracted.put("yearsExperience", 2);
            }
        } else {
            extracted.put("yearsExperience", 2);
        }

        // 4. Education extraction
        List<String> educationList = new ArrayList<>();
        Pattern eduPattern = Pattern.compile("(?i)(?:BSc|B\\.Sc|BA|B\\.A|MSc|M\\.Sc|MBA|PhD|Diploma|Bachelor|Master|Degree|University|College)[^\\n\\r]{0,100}");
        Matcher eduMatcher = eduPattern.matcher(rawText);
        while (eduMatcher.find() && educationList.size() < 5) {
            String match = eduMatcher.group().trim();
            if (match.length() > 5 && !educationList.contains(match)) {
                educationList.add(match);
            }
        }
        extracted.put("education", educationList);

        // 5. Skills detection against official Skill catalog
        List<Skill> catalog = skillRepository.findAll();
        List<Map<String, Object>> detectedSkills = new ArrayList<>();
        String lowerText = rawText.toLowerCase();

        for (Skill sk : catalog) {
            String skName = sk.getName().toLowerCase();
            if (Pattern.compile("\\b" + Pattern.quote(skName) + "\\b").matcher(lowerText).find()) {
                detectedSkills.add(Map.of(
                        "skillId", sk.getId(),
                        "skillName", sk.getName(),
                        "skillSlug", sk.getSlug(),
                        "category", sk.getCategory() != null ? sk.getCategory().name() : "TECH"
                ));
            }
        }

        extracted.put("skills", detectedSkills);
        extracted.put("rawCharacterCount", rawText.length());

        return extracted;
    }

    public void enrichWithMultiCriteriaValidation(Map<String, Object> result, String rawText, String filename, AppUser user) {
        String detectedCandidateName = extractCandidateName(rawText, filename, result);
        result.put("detectedCandidateName", detectedCandidateName);

        String registeredName = (user != null && user.getFullName() != null && !user.getFullName().isBlank())
                ? user.getFullName().trim()
                : (user != null ? user.getEmail() : null);
        result.put("registeredName", registeredName);

        List<Map<String, Object>> checks = new ArrayList<>();
        boolean nameMatchPass = true;
        double nameMatchScore = 1.0;
        String nameMatchExplanation = "No user account linked for name comparison.";

        // 1. Candidate Identity & Name Consistency Check (Strict requirement)
        if (registeredName != null && !registeredName.isBlank()) {
            if (detectedCandidateName == null || detectedCandidateName.isBlank()) {
                nameMatchPass = false;
                nameMatchScore = 0.0;
                nameMatchExplanation = "Candidate name could not be identified from the uploaded document. Official CVs must feature your full legal name at the top of the document.";
                checks.add(Map.of(
                        "code", "IDENTITY_NAME_MATCH",
                        "name", "Candidate Identity Consistency",
                        "status", "FAIL",
                        "weight", 35,
                        "detail", nameMatchExplanation
                ));
            } else {
                VerificationService.NameMatchResult matchResult = (verificationService != null)
                        ? verificationService.evaluateNameMatch(registeredName, detectedCandidateName)
                        : evaluateFallbackNameMatch(registeredName, detectedCandidateName);
                nameMatchPass = matchResult.isMatch();
                nameMatchScore = matchResult.similarity();
                nameMatchExplanation = matchResult.explanation();
                String status = nameMatchPass ? "PASS" : "FAIL";
                String detail = nameMatchPass
                        ? "Candidate name ('" + detectedCandidateName + "') matches your registered account name ('" + registeredName + "') with " + Math.round(nameMatchScore * 100) + "% patronymic consistency."
                        : "Identity Mismatch: Uploaded document belongs to '" + detectedCandidateName + "', but your registered account is '" + registeredName + "'. Only your own personal CV can be applied to your profile.";
                checks.add(Map.of(
                        "code", "IDENTITY_NAME_MATCH",
                        "name", "Candidate Identity Consistency",
                        "status", status,
                        "weight", 35,
                        "detail", detail
                ));
            }
        } else {
            checks.add(Map.of(
                    "code", "IDENTITY_NAME_MATCH",
                    "name", "Candidate Identity Consistency",
                    "status", "INFO",
                    "weight", 35,
                    "detail", "Guest or unauthenticated parsing mode (identity check bypassed)."
            ));
        }

        result.put("nameMatchPass", nameMatchPass);
        result.put("nameMatchScore", Math.round(nameMatchScore * 100.0) / 100.0);

        // 2. CV Structure & Sections Legitimacy Check
        boolean hasExpSection = rawText != null && Pattern.compile("(?i)\\b(experience|employment|work\\s+history|projects|responsibilities)\\b").matcher(rawText).find();
        boolean hasEduSection = rawText != null && Pattern.compile("(?i)\\b(education|academic|degree|university|college|bsc|ba|msc|diploma|bachelor|master|tvet)\\b").matcher(rawText).find();
        boolean hasSkillsSection = rawText != null && Pattern.compile("(?i)\\b(skills|competencies|technologies|proficiencies|expertise|technical\\s+skills)\\b").matcher(rawText).find();

        int sectionsFound = (hasExpSection ? 1 : 0) + (hasEduSection ? 1 : 0) + (hasSkillsSection ? 1 : 0);
        boolean structurePass = sectionsFound >= 2 || (rawText != null && rawText.length() > 250);
        checks.add(Map.of(
                "code", "RESUME_STRUCTURE",
                "name", "Resume Structure & Sections",
                "status", structurePass ? "PASS" : "FAIL",
                "weight", 20,
                "detail", structurePass
                        ? "Standard professional resume structure verified (Experience, Education, Competencies)."
                        : "Document lacks standard professional sections (Experience, Education, and Skills)."
        ));

        // 3. Skills Catalog Alignment Check
        @SuppressWarnings("unchecked")
        List<?> detectedSkills = (List<?>) result.get("skills");
        boolean skillsPass = detectedSkills != null && !detectedSkills.isEmpty();
        checks.add(Map.of(
                "code", "SKILLS_CATALOG_ALIGNMENT",
                "name", "Skills Catalog Alignment",
                "status", skillsPass ? "PASS" : "FAIL",
                "weight", 25,
                "detail", skillsPass
                        ? "Found " + detectedSkills.size() + " verified skill competencies aligned with EthioBridge platform catalog."
                        : "No recognized skills matching platform catalog were detected."
        ));

        // 4. Contact Information Consistency Check
        String cvEmail = (String) result.get("email");
        String cvPhone = (String) result.get("phone");
        String userEmail = user != null ? user.getEmail() : null;

        String contactStatus = "PASS";
        String contactDetail;

        if (cvEmail != null || cvPhone != null) {
            if (userEmail != null && cvEmail != null && !isEmailCompatible(userEmail, cvEmail)) {
                contactStatus = "WARN";
                contactDetail = "Detected CV email ('" + cvEmail + "') differs from registered login ('" + userEmail + "').";
            } else if (cvPhone != null && cvPhone.matches("^(?:\\+251|0)?[79]\\d{8}$")) {
                contactDetail = "Valid Ethiopian mobile contact (" + cvPhone + ") and contact coordinates verified.";
            } else {
                contactDetail = "Contact coordinates identified in CV (" + (cvEmail != null ? cvEmail : cvPhone) + ").";
            }
        } else {
            contactStatus = "WARN";
            contactDetail = "No direct email or phone number detected in document.";
        }
        checks.add(Map.of(
                "code", "CONTACT_CONSISTENCY",
                "name", "Contact Information",
                "status", contactStatus,
                "weight", 10,
                "detail", contactDetail
        ));

        // 5. Document Authenticity & Legibility Check
        int charCount = rawText != null ? rawText.length() : 0;
        boolean legibilityPass = charCount >= 60;
        checks.add(Map.of(
                "code", "DOCUMENT_LEGIBILITY",
                "name", "Document Legibility & Content",
                "status", legibilityPass ? "PASS" : "FAIL",
                "weight", 10,
                "detail", legibilityPass
                        ? "Legible text stream parsed successfully (" + charCount + " characters)."
                        : "Document contains insufficient text content or is unreadable."
        ));

        // Overall validity: nameMatchPass is STRICT requirement!
        boolean isValid = nameMatchPass && structurePass && skillsPass && legibilityPass;
        result.put("isValid", isValid);
        result.put("status", isValid ? "VERIFIED" : "REJECTED");
        result.put("validationChecks", checks);

        if (!isValid) {
            if (!nameMatchPass) {
                result.put("failureReason", "Identity Verification Failed: The CV owner name ('"
                        + (detectedCandidateName != null ? detectedCandidateName : "Unknown")
                        + "') does not match your registered profile name ('" + registeredName + "'). You can only apply your own CV.");
            } else if (!skillsPass) {
                result.put("failureReason", "Skills Requirement: No recognized competencies matching the EthioBridge catalog were detected.");
            } else if (!structurePass) {
                result.put("failureReason", "Resume Incomplete: Uploaded file does not contain standard CV sections (Experience, Education, Skills).");
            } else {
                result.put("failureReason", "Document Legibility: Uploaded file is empty or unreadable.");
            }
        } else {
            result.put("failureReason", null);
        }
    }

    public String extractCandidateName(String rawText, String filename, Map<String, Object> aiResult) {
        // 1. Check AI result fields if available
        if (aiResult != null) {
            for (String key : List.of("candidate_name", "candidateName", "name", "full_name", "fullName")) {
                Object val = aiResult.get(key);
                if (val instanceof String s && isValidNameString(s)) {
                    return s.trim();
                }
            }
            Object contact = aiResult.get("contact");
            if (contact instanceof Map<?, ?> contactMap) {
                for (String key : List.of("name", "full_name", "candidate_name")) {
                    Object val = contactMap.get(key);
                    if (val instanceof String s && isValidNameString(s)) {
                        return s.trim();
                    }
                }
            }

            // Also check summary opening sentence (e.g., "Yonas Yirgu is a Professional Specialist...")
            if (aiResult.get("summary") instanceof String sum) {
                Matcher m = Pattern.compile("^([A-Z][a-z]+(?:\\s+[A-Z][a-z]+){1,3})\\s+(?:is|has|brings|specializes|graduated)\\b").matcher(sum.trim());
                if (m.find()) {
                    String c = m.group(1).trim();
                    if (isValidNameString(c) && !isBlacklistedResumeHeading(c)) {
                        return c;
                    }
                }
            }
        }

        if (rawText != null && !rawText.isBlank()) {
            // 2. Explicit labels in text (e.g., "Name: Dawit Tadesse", "Candidate: Yonas Yirgu")
            Pattern labelPattern = Pattern.compile(
                    "(?im)^\\s*(?:Candidate(?:\\s+Name)?|Full(?:\\s+Name)?|Name|Curriculum\\s+Vitae\\s+(?:of|for)|Resume\\s+(?:of|for))\\s*[:\\-–]\\s*([A-Za-z\\u1200-\\u137F\\s.'-]{3,45})\\s*$"
            );
            Matcher labelMatcher = labelPattern.matcher(rawText);
            if (labelMatcher.find()) {
                String candidate = labelMatcher.group(1).trim();
                if (isValidNameString(candidate) && !isBlacklistedResumeHeading(candidate)) {
                    return candidate;
                }
            }

            // 3. Scan first 15 non-empty lines of CV
            String[] lines = rawText.split("\\r?\\n");
            int scanned = 0;
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                scanned++;
                if (scanned > 15) break;

                // Strip leading numbering or bullet points
                trimmed = trimmed.replaceFirst("^[•\\-*#\\d.]+\\s*", "").trim();

                // If line contains pipe or dash separator (e.g. "Dawit Tadesse | Software Engineer")
                String nameCandidate = trimmed.split("(?i)\\s*[-–|•:]\\s*")[0].trim();

                if (isValidNameString(nameCandidate) && !isBlacklistedResumeHeading(nameCandidate)) {
                    return nameCandidate;
                }
            }
        }

        // 4. Check filename (e.g. "Dawit_Tadesse_CV.pdf", "CV_Yonas_Yirgu.pdf")
        if (filename != null && !filename.isBlank()) {
            String base = filename.replaceFirst("\\.[a-zA-Z0-9]+$", "");
            base = base.replaceAll("(?i)\\b(cv|resume|curriculum|vitae|document|final|draft|v\\d+|updated|latest)\\b", " ");
            base = base.replaceAll("[_\\-+.]", " ").replaceAll("\\s+", " ").trim();
            if (isValidNameString(base) && !isBlacklistedResumeHeading(base)) {
                return base;
            }
        }

        return null;
    }

    public static boolean isValidNameString(String s) {
        if (s == null) return false;
        String trimmed = s.trim();
        if (trimmed.length() < 3 || trimmed.length() > 45) return false;

        // Must not contain digits, email symbols, URLs, brackets
        if (trimmed.matches(".*[0-9@:/_\\\\+<>{}\\[\\]()#*\"].*")) return false;

        String[] words = trimmed.split("\\s+");
        if (words.length < 1 || words.length > 5) return false;

        for (String w : words) {
            if (!w.matches("^[A-Za-z\\u1200-\\u137F.'-]+$")) {
                return false;
            }
        }
        return true;
    }

    public static boolean isBlacklistedResumeHeading(String s) {
        if (s == null) return true;
        String lower = s.toLowerCase().trim();
        Set<String> blacklisted = Set.of(
                "curriculum vitae", "resume", "cv", "personal details", "personal profile",
                "summary", "professional summary", "career objective", "objective",
                "work experience", "experience", "employment history", "education",
                "skills", "technical skills", "projects", "contact", "contact information",
                "references", "certifications", "hobbies", "languages", "about me",
                "software engineer", "full stack developer", "backend developer",
                "frontend developer", "mobile developer", "devops engineer", "web developer",
                "electrical engineer", "hotel manager", "accountant", "system administrator",
                "electrician", "plumber", "mechanic", "carpenter", "driver", "profile"
        );
        if (blacklisted.contains(lower)) return true;
        for (String b : blacklisted) {
            if (lower.equals(b) || lower.startsWith(b + " ") || lower.endsWith(" " + b)) {
                return true;
            }
        }
        return false;
    }

    private boolean isEmailCompatible(String regEmail, String cvEmail) {
        if (regEmail == null || cvEmail == null) return true;
        if (regEmail.equalsIgnoreCase(cvEmail)) return true;
        String u1 = regEmail.split("@")[0].toLowerCase().replaceAll("[._-]", "");
        String u2 = cvEmail.split("@")[0].toLowerCase().replaceAll("[._-]", "");
        return u1.contains(u2) || u2.contains(u1);
    }

    private VerificationService.NameMatchResult evaluateFallbackNameMatch(String regName, String docName) {
        if (regName == null || docName == null) return new VerificationService.NameMatchResult(false, 0.0, "Missing name");
        String r = regName.toLowerCase().replaceAll("[^a-z0-9]", "");
        String d = docName.toLowerCase().replaceAll("[^a-z0-9]", "");
        boolean match = r.equals(d) || r.contains(d) || d.contains(r);
        return new VerificationService.NameMatchResult(match, match ? 1.0 : 0.0, match ? "Name matched" : "Name mismatch");
    }

    public static String extractPlainTextFromStream(InputStream is, String filename) {
        try {
            byte[] bytes = is.readAllBytes();
            return extractPlainTextFromBytes(bytes, filename);
        } catch (Exception e) {
            return "";
        }
    }
}
