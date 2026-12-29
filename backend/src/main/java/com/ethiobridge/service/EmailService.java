package com.ethiobridge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:noreply@ethiobridge.et}")
    private String fromEmail;

    @Value("${app.email.resend-api-key:}")
    private String resendApiKey;

    @Value("${app.email.brevo-api-key:}")
    private String brevoApiKey;

    @Value("${app.email.webhook-url:}")
    private String emailWebhookUrl;

    private final java.net.http.HttpClient httpClient = java.net.http.HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(10))
            .followRedirects(java.net.http.HttpClient.Redirect.NORMAL)
            .build();

    public void sendWelcomeEmail(String toEmail, String fullName) {
        String subject = "Welcome to EthioBridge";
        String body = "Hello " + fullName + ",\n\nWelcome to EthioBridge - Ethiopia's trusted marketplace connecting talent and businesses.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendMilestoneFundedEmail(String toEmail, String milestoneTitle, BigDecimal amount) {
        String subject = "Milestone Escrow Funded";
        String body = "Milestone '" + milestoneTitle + "' with amount " + amount + " ETB has been funded in escrow. Work may now commence.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendPaymentReleasedEmail(String toEmail, String milestoneTitle, BigDecimal netAmount) {
        String subject = "Escrow Payout Released";
        String body = "Payment of " + netAmount + " ETB for milestone '" + milestoneTitle + "' has been transferred to your account/wallet.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendMilestoneRefundedEmail(String toEmail, String milestoneTitle, BigDecimal amount, String reason) {
        String subject = "Milestone Escrow Refund Processed";
        String body = "Escrow deposit of " + amount + " ETB for milestone '" + milestoneTitle + "' has been refunded to your account.\nReason: " + reason;
        dispatchEmail(toEmail, subject, body);
    }

    public void sendDisputeAlertEmail(String toEmail, String contractTitle, String reason) {
        String subject = "Urgent: Dispute Opened";
        String body = "A formal dispute has been opened regarding contract '" + contractTitle + "'. Reason: " + reason + ". Our arbitration team is reviewing the case.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        String subject = "Reset Your EthioBridge Password";
        String body = "You requested a password reset. Click the link below to set a new password:\n" + resetLink + "\n\nLink expires in 15 minutes. If you did not request this, ignore this email.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendPasswordResetCodeEmail(String toEmail, String fullName, String code) {
        String subject = "EthioBridge Password Recovery Code: " + code;
        String greeting = (fullName != null && !fullName.isBlank()) ? ("Hello " + fullName + ",") : "Hello,";
        String body = greeting
                + "\n\nYour EthioBridge password recovery code is:\n\n"
                + code
                + "\n\nThis code expires in 15 minutes. Enter it on the Password Recovery screen to set a new password."
                + "\nIf you did not request a password reset, please ignore this email.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendRegistrationVerificationEmail(String toEmail, String code) {
        String subject = "Verify Your EthioBridge Email";
        String body = "Hello,\n\nYour EthioBridge email verification code is:\n\n"
                + code
                + "\n\nThis code expires in 15 minutes. Enter it on the registration screen to verify your email address.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendSavedSearchAlertEmail(String toEmail, String fullName, String alertName, String listingTitle, String listingUrl) {
        String subject = "New Opportunity Matching '" + alertName + "'";
        String greeting = (fullName != null && !fullName.isBlank()) ? ("Hello " + fullName + ",") : "Hello,";
        String body = greeting
                + "\n\nA new opportunity matching your saved alert '" + alertName + "' was just posted on EthioBridge:\n\n"
                + listingTitle + "\n"
                + listingUrl
                + "\n\nLog in to EthioBridge to view details and apply.";
        dispatchEmail(toEmail, subject, body);
    }

    public void sendSupportInquiryEmail(String fromEmail, String mode, String subjectLine, String message) {
        String typeLabel = "help".equalsIgnoreCase(mode) ? "Help & Support Ticket" : "Contact Us Inquiry";
        String subject = "[EthioBridge " + typeLabel + "] " + (subjectLine != null && !subjectLine.isBlank() ? subjectLine : "New Message");
        String body = "Type: " + typeLabel
                + "\nFrom: " + fromEmail
                + "\nSubject: " + (subjectLine != null ? subjectLine : "")
                + "\n\nMessage:\n" + message;
        dispatchEmail("ethiobridgesupport@gmail.com", subject, body);
    }

    public void sendAdminSupportReplyEmail(String toEmail, String subjectLine, String message) {
        String subject = (subjectLine != null && !subjectLine.isBlank()) ? subjectLine : "EthioBridge Support Reply";
        String body = "Hello,\n\n" + message + "\n\nBest regards,\nEthioBridge Support Team (ethiobridgesupport@gmail.com)";
        dispatchEmail(toEmail, subject, body);
    }

    private void dispatchEmail(String toEmail, String subject, String body) {
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            if (emailWebhookUrl != null && !emailWebhookUrl.isBlank()) {
                if (sendViaWebhook(toEmail, subject, body)) {
                    return;
                }
            }
            if (resendApiKey != null && !resendApiKey.isBlank()) {
                if (sendViaResend(toEmail, subject, body)) {
                    return;
                }
            }
            if (brevoApiKey != null && !brevoApiKey.isBlank()) {
                if (sendViaBrevo(toEmail, subject, body)) {
                    return;
                }
            }

            boolean hasRealMailHost = mailHost != null && !mailHost.isBlank() && !mailHost.equalsIgnoreCase("localhost");
            if (mailSender != null && hasRealMailHost) {
                try {
                    SimpleMailMessage msg = new SimpleMailMessage();
                    msg.setFrom(fromEmail);
                    msg.setTo(toEmail);
                    msg.setSubject(subject);
                    msg.setText(body);
                    mailSender.send(msg);
                    log.info("[SMTP MAIL SENT] To: {} | Subject: {}", toEmail, subject);
                    return;
                } catch (Exception ex) {
                    log.warn("SMTP mail delivery failed, falling back to log: {}", ex.getMessage());
                }
            }

            // Transactional log fallback (when mail host is not configured)
            log.info("[EMAIL DISPATCHED] To: {} | Subject: {} | Body: {}", toEmail, subject, body.replace("\n", " "));
        });
    }

    private boolean sendViaWebhook(String toEmail, String subject, String body) {
        try {
            String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
                    java.util.Map.of("to", toEmail, "subject", subject, "body", body)
            );
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(emailWebhookUrl.trim()))
                    .header("Content-Type", "application/json")
                    .timeout(java.time.Duration.ofSeconds(15))
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                    .build();
            java.net.http.HttpResponse<String> resp = httpClient.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 400) {
                log.info("[WEBHOOK MAIL SENT] To: {} | Subject: {}", toEmail, subject);
                return true;
            }
            log.warn("Webhook mail delivery failed (HTTP {}): {}", resp.statusCode(), resp.body());
        } catch (Exception ex) {
            log.warn("Webhook mail delivery error: {}", ex.getMessage());
        }
        return false;
    }

    private boolean sendViaResend(String toEmail, String subject, String body) {
        try {
            String sender = (fromEmail != null && !fromEmail.isBlank() && !fromEmail.endsWith(".et"))
                    ? "EthioBridge <onboarding@resend.dev>"
                    : "EthioBridge <onboarding@resend.dev>";
            String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
                    java.util.Map.of(
                            "from", sender,
                            "to", java.util.List.of(toEmail),
                            "subject", subject,
                            "text", body
                    )
            );
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://api.resend.com/emails"))
                    .header("Authorization", "Bearer " + resendApiKey.trim())
                    .header("Content-Type", "application/json")
                    .timeout(java.time.Duration.ofSeconds(15))
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                    .build();
            java.net.http.HttpResponse<String> resp = httpClient.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                log.info("[RESEND MAIL SENT] To: {} | Subject: {}", toEmail, subject);
                return true;
            }
            log.warn("Resend delivery failed (HTTP {}): {}", resp.statusCode(), resp.body());
        } catch (Exception ex) {
            log.warn("Resend delivery error: {}", ex.getMessage());
        }
        return false;
    }

    private boolean sendViaBrevo(String toEmail, String subject, String body) {
        try {
            String senderEmail = (fromEmail != null && fromEmail.contains("@")) ? fromEmail : "noreply@ethiobridge.et";
            String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
                    java.util.Map.of(
                            "sender", java.util.Map.of("name", "EthioBridge", "email", senderEmail),
                            "to", java.util.List.of(java.util.Map.of("email", toEmail)),
                            "subject", subject,
                            "textContent", body
                    )
            );
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://api.brevo.com/v3/smtp/email"))
                    .header("api-key", brevoApiKey.trim())
                    .header("Content-Type", "application/json")
                    .timeout(java.time.Duration.ofSeconds(15))
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                    .build();
            java.net.http.HttpResponse<String> resp = httpClient.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                log.info("[BREVO MAIL SENT] To: {} | Subject: {}", toEmail, subject);
                return true;
            }
            log.warn("Brevo delivery failed (HTTP {}): {}", resp.statusCode(), resp.body());
        } catch (Exception ex) {
            log.warn("Brevo delivery error: {}", ex.getMessage());
        }
        return false;
    }
}
