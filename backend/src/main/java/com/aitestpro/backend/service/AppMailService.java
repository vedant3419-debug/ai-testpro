package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.config.MailProperties;
import com.aitestpro.backend.domain.MailOutboxMessage;
import com.aitestpro.backend.repository.MailOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Sends mail via SMTP when configured, otherwise stores messages in {@code mail_outbox}
 * so the college demo works without real credentials.
 */
@Service
public class AppMailService {

    private static final Logger log = LoggerFactory.getLogger(AppMailService.class);

    private final MailProperties mailProperties;
    private final MailOutboxRepository mailOutboxRepository;
    private final JavaMailSender javaMailSender;

    public AppMailService(
            MailProperties mailProperties,
            MailOutboxRepository mailOutboxRepository,
            JavaMailSender javaMailSender
    ) {
        this.mailProperties = mailProperties;
        this.mailOutboxRepository = mailOutboxRepository;
        this.javaMailSender = javaMailSender;
    }

    @Transactional
    public void send(String recipient, String subject, String body) {
        deliver(recipient, subject, body, false);
    }

    /** OTP email — never logs the message body (contains the code). */
    @Transactional
    public void sendOtpMail(String recipient, String subject, String body) {
        deliver(recipient, subject, body, true);
    }

    private void deliver(String recipient, String subject, String body, boolean otpMail) {
        if (mailProperties.isLocalMode()) {
            mailOutboxRepository.save(new MailOutboxMessage(recipient, subject, body));
            if (otpMail) {
                log.info("LOCAL OTP MAIL queued for {} | {}", recipient, subject);
            } else {
                log.info("LOCAL MAIL to {} | {}", recipient, subject);
            }
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailProperties.getFrom());
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(body);
            javaMailSender.send(message);
            mailOutboxRepository.save(new MailOutboxMessage(recipient, subject, body));
            if (otpMail) {
                log.info("OTP MAIL sent to {} | {}", recipient, subject);
            }
        } catch (MailException | IllegalArgumentException ex) {
            Throwable root = ex;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            log.error("Failed to send mail to {} ({})", recipient, subject, ex);
            String hint = root.getMessage() == null ? ex.getMessage() : root.getMessage();
            throw new BusinessException(
                    "Could not send email OTP to " + recipient
                            + ". Gmail needs a 16-character App Password (not your normal login password). "
                            + "Google Account → Security → 2-Step Verification → App passwords. Details: "
                            + hint);
        }
    }

    @Transactional(readOnly = true)
    public List<MailOutboxMessage> recentInbox(String recipientFilter) {
        if (recipientFilter == null || recipientFilter.isBlank()) {
            return mailOutboxRepository.findTop20ByOrderByCreatedAtDesc();
        }
        return mailOutboxRepository.findTop20ByRecipientIgnoreCaseOrderByCreatedAtDesc(recipientFilter.trim());
    }
}
