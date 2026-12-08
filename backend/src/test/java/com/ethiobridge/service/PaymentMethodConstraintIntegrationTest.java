package com.ethiobridge.service;

import com.ethiobridge.controller.PaymentController;
import com.ethiobridge.entity.AppUser;
import com.ethiobridge.entity.PaymentTransaction;
import com.ethiobridge.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:payment_methods_v30_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "chapa.secret-key=",
        "app.payment.simulation.enabled=true"
})
@Import({PaymentService.class, AuditLogService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaymentMethodConstraintIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentTransactionRepository paymentRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockBean
    private NotificationService notificationService;

    @MockBean
    private EscrowLedgerService escrowLedgerService;

    @Test
    @DisplayName("V30 migration expands chk_payment_method so ALL 14 payment rails commit cleanly with AuditLog")
    void testV30MigrationAllowsAllPaymentMethodsInRealTransactions() throws Exception {
        // 1. Reproduce legacy V5 constraint on payment_transaction
        jdbcTemplate.execute("ALTER TABLE payment_transaction DROP CONSTRAINT IF EXISTS chk_payment_method");
        jdbcTemplate.execute("ALTER TABLE payment_transaction ADD CONSTRAINT chk_payment_method " +
                "CHECK (payment_method IN ('TELEBIRR', 'CBE_BIRR', 'CHAPA', 'CARD'))");

        AppUser user = new AppUser(UUID.randomUUID(), "payer-" + UUID.randomUUID() + "@ethiobridge.com", "Test Payer");
        final AppUser savedUser = userRepository.saveAndFlush(user);

        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);

        // Before V30: ENAT_BANK fails against V5 constraint
        assertThrows(DataIntegrityViolationException.class, () ->
                txTemplate.executeWithoutResult(status -> {
                    PaymentTransaction legacyFail = new PaymentTransaction(
                            UUID.randomUUID(), UUID.randomUUID(), savedUser.getId(),
                            new BigDecimal("2500.00"), "ENAT_BANK", "ENT-LEGACY-" + UUID.randomUUID(), "SIMULATED_PENDING"
                    );
                    paymentRepository.saveAndFlush(legacyFail);
                })
        );

        // 2. Apply actual Flyway V30 SQL migration
        try (Connection conn = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("db/migration/V30__expand_payment_method_constraint.sql"));
        }

        // 3. Test EVERY payment method exposed by PaymentController in real Spring transactions
        PaymentController controller = new PaymentController(paymentService, null, null, null);
        List<Map<String, Object>> availableMethods = controller.getAvailablePaymentMethods().getBody();
        assertNotNull(availableMethods);
        assertEquals(14, availableMethods.size());

        long initialAuditCount = auditLogRepository.count();

        for (Map<String, Object> methodSpec : availableMethods) {
            String railId = String.valueOf(methodSpec.get("id"));
            UUID contractId = UUID.randomUUID();
            UUID milestoneId = UUID.randomUUID();

            Map<String, Object> resp = txTemplate.execute(status ->
                    paymentService.initializeCheckout(
                            contractId, milestoneId, savedUser.getId(),
                            new BigDecimal("2500.00"), "Escrow deposit", railId, "https://ethiobridge.onrender.com")
            );

            assertNotNull(resp);
            assertEquals("success", resp.get("status"), "Failed for rail: " + railId);
            String txRef = String.valueOf(resp.get("txRef"));
            PaymentTransaction persisted = paymentRepository.findByTransactionRef(txRef).orElseThrow();
            assertEquals(railId, persisted.getPaymentMethod());
        }

        assertEquals(initialAuditCount + availableMethods.size(), auditLogRepository.count(),
                "Every payment method must persist both PaymentTransaction and AuditLog");
    }
}
