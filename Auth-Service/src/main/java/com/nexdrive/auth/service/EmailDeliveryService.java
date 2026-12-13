package com.nexdrive.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(EmailDeliveryService.class);
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String fromAddress;

    public EmailDeliveryService(ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${nexdrive.email.from:}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.fromAddress = fromAddress;
    }

    public void sendVerificationCode(String recipient, String code) {
        String body = """
                Hello,

                Welcome to NexDrive!

                Your email verification OTP is: %s

                This OTP is valid for 5 minutes.
                Please do not share this OTP with anyone.

                If you did not request this verification, please ignore this email.

                Regards,
                NexDrive Team
                """.formatted(code);
        send(recipient, "NexDrive - Email Verification", body);
    }

    public void sendPasswordResetCode(String recipient, String code) {
        String body = """
                Hello,

                We received a request to set or reset your NexDrive password.

                Your password reset OTP is: %s

                This OTP is valid for 5 minutes.

                If you did not request this change, ignore this email.
                Your existing password remains unchanged.

                Regards,
                NexDrive Team
                """.formatted(code);
        send(recipient, "NexDrive - Password Reset", body);
    }

    private void send(String recipient, String subject, String body) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || fromAddress.isBlank()) {
            log.error("OTP email delivery is unavailable: SMTP sender or SMTP_FROM is not configured");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured. Check the Auth-Service SMTP environment variables.");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);

        try {
            mailSender.send(message);
            log.info("NexDrive OTP email accepted by the configured SMTP server");
        } catch (RuntimeException exception) {
            // Never log the recipient, OTP, SMTP credentials, or message body.
            log.error("NexDrive OTP email could not be submitted to SMTP", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email. Check the Auth-Service logs and try again.");
        }
    }
}
