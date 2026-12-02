package com.aitestpro.backend.config;

import jakarta.mail.internet.MimeMessage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.io.InputStream;
import java.util.Properties;

/**
 * Ensures a {@link JavaMailSender} bean always exists.
 * Local demo mode never calls send(); SMTP mode needs MAIL_HOST / credentials.
 */
@Configuration
public class MailConfig {

    @Bean
    @ConditionalOnMissingBean(JavaMailSender.class)
    public JavaMailSender javaMailSender(MailProperties mailProperties, Environment environment) {
        if (mailProperties.isLocalMode()) {
            return new NoOpJavaMailSender();
        }
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(first(environment, "smtp.gmail.com", "MAIL_HOST", "spring.mail.host"));
        sender.setPort(Integer.parseInt(first(environment, "587", "MAIL_PORT", "spring.mail.port")));
        String username = blankToNull(first(environment, "", "MAIL_USERNAME", "spring.mail.username"));
        String password = blankToNull(first(environment, "", "MAIL_PASSWORD", "spring.mail.password"));
        if (username != null) {
            sender.setUsername(username);
        }
        if (password != null) {
            sender.setPassword(password);
        }
        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", username != null ? "true" : "false");
        props.put("mail.smtp.starttls.enable", "true");
        return sender;
    }

    /** Process environment wins; otherwise the value loaded from the repo .env file. */
    private static String first(Environment environment, String fallback, String... keys) {
        for (String key : keys) {
            String value = environment.getProperty(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return fallback;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static final class NoOpJavaMailSender implements JavaMailSender {
        @Override
        public MimeMessage createMimeMessage() {
            return new JavaMailSenderImpl().createMimeMessage();
        }

        @Override
        public MimeMessage createMimeMessage(InputStream contentStream) throws MailException {
            return createMimeMessage();
        }

        @Override
        public void send(MimeMessage mimeMessage) throws MailException {
            // local mode uses mail_outbox instead
        }

        @Override
        public void send(MimeMessage... mimeMessages) throws MailException {
        }

        @Override
        public void send(SimpleMailMessage simpleMessage) throws MailException {
        }

        @Override
        public void send(SimpleMailMessage... simpleMessages) throws MailException {
        }
    }
}
