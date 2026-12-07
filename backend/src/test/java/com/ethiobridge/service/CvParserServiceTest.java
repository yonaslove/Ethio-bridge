package com.ethiobridge.service;

import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.Skill;
import com.ethiobridge.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CvParserServiceTest {

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @Mock
    private VerificationService verificationService;

    @InjectMocks
    private CvParserService cvParserService;

    @BeforeEach
    void setUp() {
        Skill java = new Skill();
        java.setId(1L);
        java.setName("Java");
        java.setSlug("java");

        Skill angular = new Skill();
        angular.setId(2L);
        angular.setName("Angular");
        angular.setSlug("angular");

        Skill spring = new Skill();
        spring.setId(3L);
        spring.setName("Spring Boot");
        spring.setSlug("spring-boot");

        when(skillRepository.findAll()).thenReturn(List.of(java, angular, spring));
    }

    @Test
    @DisplayName("Should extract contact details, skills, and experience from plain CV text")
    void testParseText() {
        String cvText = """
                Alemayehu Kebede
                Email: alemayehu.dev@ethiobridge.et | Phone: +251911445566
                Summary:
                Full Stack Developer with 4 years of experience building web applications.
                
                Skills:
                - Java, Spring Boot, Hibernate
                - Angular, TypeScript, HTML5, CSS3
                - PostgreSQL, Docker, Git, CI/CD
                
                Education:
                BSc in Computer Science, Addis Ababa University (2018 - 2022)
                
                Experience:
                Software Engineer at FinTech Ethiopia (2022 - Present)
                """;

        Map<String, Object> result = cvParserService.parseCvText(cvText);

        assertNotNull(result);
        assertEquals("alemayehu.dev@ethiobridge.et", result.get("email"));
        assertTrue(result.get("phone").toString().contains("251"));
        assertEquals(4, result.get("yearsExperience"));
        assertEquals("Alemayehu Kebede", result.get("detectedCandidateName"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> skills = (List<Map<String, Object>>) result.get("skills");
        assertNotNull(skills);
        assertTrue(skills.stream().anyMatch(s -> "Java".equals(s.get("skillName"))));
        assertTrue(skills.stream().anyMatch(s -> "Angular".equals(s.get("skillName"))));
        assertTrue(skills.stream().anyMatch(s -> "Spring Boot".equals(s.get("skillName"))));

        @SuppressWarnings("unchecked")
        List<String> education = (List<String>) result.get("education");
        assertNotNull(education);
        assertFalse(education.isEmpty());
        assertTrue(education.stream().anyMatch(e -> e.contains("BSc")));
    }

    @Test
    @DisplayName("Should strictly REJECT when registered user does not match CV owner")
    void testRejectWhenCandidateNameMismatchesRegisteredUser() {
        AppUser registeredUser = new AppUser(UUID.randomUUID(), "dawit.t@ethiobridge.et", "Dawit Tadesse");

        String thirdPartyCv = """
                Yonas Yirgu
                Email: yonas.yirgu@gmail.com | Phone: +251911223344
                Summary:
                Backend Specialist with 5 years experience in distributed systems.
                
                Skills:
                - Java, Spring Boot
                
                Experience:
                5 years building high scale backend APIs.
                
                Education:
                BSc Computer Science, Addis Ababa University.
                """;

        when(verificationService.evaluateNameMatch("Dawit Tadesse", "Yonas Yirgu"))
                .thenReturn(new VerificationService.NameMatchResult(false, 0.12, "First/Given name mismatch: 'Dawit' vs 'Yonas'"));

        Map<String, Object> result = cvParserService.parseCvText(thirdPartyCv, registeredUser);

        assertNotNull(result);
        assertEquals("Yonas Yirgu", result.get("detectedCandidateName"));
        assertEquals("Dawit Tadesse", result.get("registeredName"));
        assertEquals(false, result.get("nameMatchPass"));
        assertEquals(false, result.get("isValid"));
        assertEquals("REJECTED", result.get("status"));
        assertNotNull(result.get("failureReason"));
        assertTrue(result.get("failureReason").toString().contains("Identity Verification Failed"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> checks = (List<Map<String, Object>>) result.get("validationChecks");
        assertNotNull(checks);
        Map<String, Object> idCheck = checks.stream()
                .filter(c -> "IDENTITY_NAME_MATCH".equals(c.get("code")))
                .findFirst().orElseThrow();
        assertEquals("FAIL", idCheck.get("status"));
    }

    @Test
    @DisplayName("Should PASS verification when registered name matches CV owner")
    void testPassWhenCandidateNameMatchesRegisteredUser() {
        AppUser registeredUser = new AppUser(UUID.randomUUID(), "dawit.t@ethiobridge.et", "Dawit Tadesse");

        String ownCv = """
                Dawit Tadesse
                Email: dawit.t@ethiobridge.et | Phone: +251911556677
                Summary:
                Senior Full Stack Engineer with 5 years experience.
                
                Skills:
                - Java, Angular, Spring Boot
                
                Experience:
                Lead Engineer at Tech Hub Ethiopia.
                
                Education:
                BSc in Software Engineering - AAU.
                """;

        when(verificationService.evaluateNameMatch("Dawit Tadesse", "Dawit Tadesse"))
                .thenReturn(new VerificationService.NameMatchResult(true, 1.0, "Exact character match."));

        Map<String, Object> result = cvParserService.parseCvText(ownCv, registeredUser);

        assertNotNull(result);
        assertEquals("Dawit Tadesse", result.get("detectedCandidateName"));
        assertEquals("Dawit Tadesse", result.get("registeredName"));
        assertEquals(true, result.get("nameMatchPass"));
        assertEquals(true, result.get("isValid"));
        assertEquals("VERIFIED", result.get("status"));
        assertNull(result.get("failureReason"));
    }

    @Test
    @DisplayName("Should handle CV text with no contacts gracefully without errors")
    void testParseEmptyTextGraceful() {
        Map<String, Object> result = cvParserService.parseCvText("Just some generic notes with no email or phone");
        assertNotNull(result);
        assertNull(result.get("email"));
        assertNull(result.get("phone"));
    }
}
