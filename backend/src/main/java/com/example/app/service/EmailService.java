package com.example.app.service;

import com.example.app.entity.Role;
import com.example.app.entity.User;
import com.example.app.repository.UserRepository;
import com.example.app.repository.UserStoreAccessRepository;
import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Stream;

/**
 * Sends emails for low-stock and delayed restock order alerts via Gmail SMTP.
 * Set GMAIL_USER (your Gmail address), GMAIL_APP_PASSWORD (App Password from Google Account),
 * and EMAIL_NOTIFICATIONS_ENABLED=true.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final UserRepository userRepository;
    private final UserStoreAccessRepository userStoreAccessRepository;
    private final JavaMailSender mailSender;

    @Value("${app.notifications.email-enabled:false}")
    private boolean emailEnabled;

    @Value("${app.notifications.from-address:}")
    private String fromAddress;

    public EmailService(UserRepository userRepository,
                        UserStoreAccessRepository userStoreAccessRepository,
                        JavaMailSender mailSender) {
        this.userRepository = userRepository;
        this.userStoreAccessRepository = userStoreAccessRepository;
        this.mailSender = mailSender;
    }

    /** Users who should receive store-level alerts: OWNERs + users with access to the store. */
    public List<User> getNotificationRecipientsForStore(Long storeId) {
        List<User> owners = userRepository.findByRole(Role.OWNER);
        List<User> withAccess = userStoreAccessRepository.findByStore_Id(storeId).stream()
                .map(usa -> usa.getUser())
                .toList();
        return Stream.concat(owners.stream(), withAccess.stream())
                .distinct()
                .toList();
    }

    public void sendLowStockAlert(Long storeId, String storeName, List<String> productSummaries) {
        String subject = "Low stock alert: " + storeName;
        String body = "The following items are below restock threshold in " + storeName + ":\n\n"
                + String.join("\n", productSummaries)
                + "\n\nPlease place a restock order or adjust stock.";
        sendToStoreRecipients(storeId, subject, body);
    }

    public void sendDelayedOrderAlert(Long storeId, String storeName, Long orderId, String expectedDeliverySummary) {
        String subject = "Restock order delayed: " + storeName;
        String body = "A restock order (#" + orderId + ") for " + storeName
                + " was expected by " + expectedDeliverySummary + " but has not been delivered yet.\n\n"
                + "Please check the order status and follow up with the supplier.";
        sendToStoreRecipients(storeId, subject, body);
    }

    private void sendToStoreRecipients(Long storeId, String subject, String body) {
        if (!emailEnabled) {
            log.warn("Email skipped: set EMAIL_NOTIFICATIONS_ENABLED=true to send low-stock/delayed-order emails");
            return;
        }
        if (fromAddress == null || fromAddress.isBlank()) {
            log.warn("Email skipped: set GMAIL_USER and GMAIL_APP_PASSWORD (Gmail SMTP) so emails can be sent");
            return;
        }
        List<User> recipients = getNotificationRecipientsForStore(storeId);
        for (User u : recipients) {
            String email = u.getEmail();
            if (email == null || email.isBlank()) continue;
            try {
                sendViaSmtp(email, subject, body);
                log.info("Email sent to {} for store {}: {}", email, storeId, subject);
            } catch (Exception e) {
                log.warn("Failed to send email to {}: {}", email, e.getMessage());
            }
        }
        if (recipients.stream().allMatch(u -> u.getEmail() == null || u.getEmail().isBlank())) {
            log.warn("Email skipped: no recipients have an email address set in profile (storeId={})", storeId);
        }
    }

    private void sendViaSmtp(String to, String subject, String text) throws MessagingException {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress.trim());
        message.setTo(to.trim());
        message.setSubject(subject);
        message.setText(text);
        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new MessagingException("SMTP send failed: " + e.getMessage(), e);
        }
    }
}
