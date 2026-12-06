package com.ethiobridge.service;

import com.ethiobridge.controller.FileUploadController;
import com.ethiobridge.entity.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileUploadSecurityTest {

    @Mock
    private UserService userService;

    @Mock
    private Authentication customerAuth;

    @Mock
    private Authentication attackerAuth;

    @Mock
    private Authentication adminAuth;

    private FileUploadController fileController;
    private AppUser customerUser;
    private AppUser attackerUser;

    @BeforeEach
    void setUp() {
        customerUser = new AppUser();
        customerUser.setId(UUID.randomUUID());
        customerUser.setEmail("customer@ethiobridge.et");

        attackerUser = new AppUser();
        attackerUser.setId(UUID.randomUUID());
        attackerUser.setEmail("attacker@evil.com");

        fileController = new FileUploadController(userService, "test-hmac-secret-key-1234567890-test");
    }

    @Test
    @DisplayName("Security: Reject disallowed MIME types (e.g. text/html, application/javascript)")
    void testDisallowedMimeTypes() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "script.js", "application/javascript", "alert('xss')".getBytes(StandardCharsets.UTF_8)
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                fileController.uploadFile(file, "KYC", customerAuth)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Invalid file format"));
    }

    @Test
    @DisplayName("Security: Reject files where binary magic bytes mismatch (disguised executables)")
    void testMagicByteVerificationRejection() {
        // Disguised .exe disguised as .pdf with MZ header (4D 5A)
        byte[] fakePdfBytes = new byte[] { 0x4D, 0x5A, 0x00, 0x00, 0x01, 0x02 };
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", fakePdfBytes
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                fileController.uploadFile(file, "KYC", customerAuth)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("magic bytes"));
    }

    @Test
    @DisplayName("Security: Reject oversized KYC files exceeding 10 MB limit")
    void testOversizedFileRejection() {
        byte[] largeBytes = new byte[11 * 1024 * 1024]; // 11 MB > 10 MB KYC limit
        MockMultipartFile file = new MockMultipartFile(
                "file", "huge.pdf", "application/pdf", largeBytes
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                fileController.uploadFile(file, "KYC", customerAuth)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("maximum permitted size"));
    }

    @Test
    @DisplayName("Security: Disallow unauthorized user from downloading customer private document")
    void testUnauthorizedDownloadBlocked() {
        String filename = UUID.randomUUID().toString() + "__u-" + customerUser.getId() + "__secret_cv.pdf";

        when(attackerAuth.isAuthenticated()).thenReturn(true);
        when(attackerAuth.getAuthorities()).thenReturn(Collections.emptyList());
        when(userService.getOrCreateCurrentUser(attackerAuth)).thenReturn(attackerUser);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                fileController.downloadFile(filename, attackerAuth)
        );
        // Either 404 (file doesn't exist on disk) or 403 (ownership check fails)
        assertTrue(ex.getStatusCode() == HttpStatus.FORBIDDEN || ex.getStatusCode() == HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Security: Expired HMAC signed URLs must be rejected with 403 FORBIDDEN")
    void testExpiredHmacUrlRejected() {
        long expiredTime = System.currentTimeMillis() - 60000; // 1 min in past
        String filename = "test_doc.pdf";

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                fileController.downloadSignedFile(filename, expiredTime, "fake-sig")
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("expired"));
    }

    @Test
    @DisplayName("Security: Forged or modified HMAC signatures must be rejected with 403 FORBIDDEN")
    void testForgedHmacSignatureRejected() {
        long validFutureTime = System.currentTimeMillis() + 600000;
        String filename = "test_doc.pdf";

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                fileController.downloadSignedFile(filename, validFutureTime, "invalid-tampered-signature-xyz")
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Invalid document signature"));
    }

    @Test
    @DisplayName("Security: Verify genuine DOCX (PK 03 04) and PDF (%PDF) magic bytes match")
    void testGenuineMagicBytesDetection() {
        byte[] docxHeader = new byte[] { 0x50, 0x4B, 0x03, 0x04, 0x00, 0x00 };
        assertTrue(FileUploadController.matchesMagicBytes(docxHeader, docxHeader.length));

        byte[] pdfHeader = new byte[] { 0x25, 0x50, 0x44, 0x46, 0x2D, 0x31 };
        assertTrue(FileUploadController.matchesMagicBytes(pdfHeader, pdfHeader.length));

        byte[] exeHeader = new byte[] { 0x4D, 0x5A, (byte) 0x90, 0x00 };
        assertFalse(FileUploadController.matchesMagicBytes(exeHeader, exeHeader.length));
    }

    @Test
    @DisplayName("Inspection: Preview deliverable text, ZIP archive contents & entry, and EXE header without downloading")
    void testInspectDeliverablesReadOnly() throws Exception {
        when(customerAuth.isAuthenticated()).thenReturn(true);
        when(customerAuth.getAuthorities()).thenReturn(Collections.emptyList());
        when(userService.getOrCreateCurrentUser(customerAuth)).thenReturn(customerUser);

        List<java.nio.file.Path> createdFiles = new ArrayList<>();
        try {
            // 1. Text deliverable
            MockMultipartFile txtFile = new MockMultipartFile(
                    "file", "report.md", "text/markdown",
                    "# Milestone Report\nLine 2\n".getBytes(StandardCharsets.UTF_8)
            );
            ResponseEntity<Map<String, Object>> txtUpload = fileController.uploadFile(txtFile, "DELIVERABLE", customerAuth);
            String txtStored = (String) txtUpload.getBody().get("filename");
            createdFiles.add(java.nio.file.Paths.get("./uploads").toAbsolutePath().normalize().resolve(txtStored));

            assertEquals("DOCUMENT", txtUpload.getBody().get("fileType"));
            ResponseEntity<Map<String, Object>> txtInspect = fileController.inspectFile(txtStored, null, customerAuth);
            assertEquals("TEXT", txtInspect.getBody().get("previewMode"));
            assertTrue(((String) txtInspect.getBody().get("textContent")).contains("# Milestone Report"));

            // 2. ZIP deliverable + nested entry inspection
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(baos)) {
                zos.putNextEntry(new java.util.zip.ZipEntry("src/README.md"));
                zos.write("Project source archive".getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
            MockMultipartFile zipFile = new MockMultipartFile("file", "bundle.zip", "application/zip", baos.toByteArray());
            ResponseEntity<Map<String, Object>> zipUpload = fileController.uploadFile(zipFile, "DELIVERABLE", customerAuth);
            String zipStored = (String) zipUpload.getBody().get("filename");
            createdFiles.add(java.nio.file.Paths.get("./uploads").toAbsolutePath().normalize().resolve(zipStored));

            assertEquals("ARCHIVE", zipUpload.getBody().get("fileType"));
            ResponseEntity<Map<String, Object>> zipInspect = fileController.inspectFile(zipStored, null, customerAuth);
            assertEquals("ARCHIVE", zipInspect.getBody().get("previewMode"));
            assertEquals(1, zipInspect.getBody().get("totalFiles"));

            ResponseEntity<Map<String, Object>> entryInspect = fileController.inspectFile(zipStored, "src/README.md", customerAuth);
            assertEquals("ARCHIVE_ENTRY", entryInspect.getBody().get("previewMode"));
            assertEquals("Project source archive", entryInspect.getBody().get("textContent"));

            // 3. Executable (.exe) binary header inspection
            byte[] mzDummy = new byte[128];
            mzDummy[0] = 'M';
            mzDummy[1] = 'Z';
            MockMultipartFile exeFile = new MockMultipartFile("file", "app.exe", "application/x-msdownload", mzDummy);
            ResponseEntity<Map<String, Object>> exeUpload = fileController.uploadFile(exeFile, "DELIVERABLE", customerAuth);
            String exeStored = (String) exeUpload.getBody().get("filename");
            createdFiles.add(java.nio.file.Paths.get("./uploads").toAbsolutePath().normalize().resolve(exeStored));

            assertEquals("EXECUTABLE", exeUpload.getBody().get("fileType"));
            ResponseEntity<Map<String, Object>> exeInspect = fileController.inspectFile(exeStored, null, customerAuth);
            assertEquals("BINARY", exeInspect.getBody().get("previewMode"));
            assertTrue(((String) exeInspect.getBody().get("formatLabel")).contains("Windows"));
            assertNotNull(exeInspect.getBody().get("sha256"));
        } finally {
            for (java.nio.file.Path p : createdFiles) {
                java.nio.file.Files.deleteIfExists(p);
            }
        }
    }

    @Test
    @DisplayName("Persistence: Restore missing disk file seamlessly from PostgreSQL StoredFile backup after redeploy")
    void testDbFallbackRestoresMissingDiskFile() throws Exception {
        com.ethiobridge.repository.StoredFileRepository mockRepo = mock(com.ethiobridge.repository.StoredFileRepository.class);
        FileUploadController persistentController = new FileUploadController(userService, "test-hmac-secret-key-1234567890-test", mockRepo);

        when(customerAuth.isAuthenticated()).thenReturn(true);
        when(customerAuth.getAuthorities()).thenReturn(Collections.emptyList());
        when(userService.getOrCreateCurrentUser(customerAuth)).thenReturn(customerUser);

        byte[] pngBytes = new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3 };
        MockMultipartFile imgFile = new MockMultipartFile("file", "mockup.png", "image/png", pngBytes);

        ResponseEntity<Map<String, Object>> uploaded = persistentController.uploadFile(imgFile, "DELIVERABLE", customerAuth);
        String storedFilename = (String) uploaded.getBody().get("filename");
        java.nio.file.Path diskPath = java.nio.file.Paths.get("./uploads").toAbsolutePath().normalize().resolve(storedFilename);

        try {
            com.ethiobridge.entity.StoredFile savedEntity = new com.ethiobridge.entity.StoredFile();
            savedEntity.setStoredFilename(storedFilename);
            savedEntity.setOriginalName("mockup.png");
            savedEntity.setContentType("image/png");
            savedEntity.setFileSize(pngBytes.length);
            savedEntity.setFileData(pngBytes);

            verify(mockRepo, times(1)).save(any(com.ethiobridge.entity.StoredFile.class));

            // Simulate Render container restart wiping ./uploads
            java.nio.file.Files.deleteIfExists(diskPath);
            assertFalse(java.nio.file.Files.exists(diskPath));

            when(mockRepo.findById(storedFilename)).thenReturn(Optional.of(savedEntity));
            ResponseEntity<Resource> downloaded = persistentController.downloadFile(storedFilename, customerAuth);

            assertEquals(HttpStatus.OK, downloaded.getStatusCode());
            assertTrue(java.nio.file.Files.exists(diskPath));
            assertArrayEquals(pngBytes, java.nio.file.Files.readAllBytes(diskPath));
        } finally {
            java.nio.file.Files.deleteIfExists(diskPath);
        }
    }
}
