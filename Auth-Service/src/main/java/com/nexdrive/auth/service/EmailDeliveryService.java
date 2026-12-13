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

    public EmailDeliveryService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${nexdrive.email.from:}") String fromAddress
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.fromAddress = fromAddress;
    }

    public void sendPasswordResetCode(String recipient, String code) {\n        sendCode(recipient, code, "NexDrive - Password Reset", """\n                Hello,\n\n                We received a request to set or reset your NexDrive password.\n\n                Your password reset OTP is: %s\n\n                This OTP is valid for 5 minutes.\n\n                If you did not request this change, ignore this email. Your existing password remains unchanged.\n\n                Regards,\n                NexDrive Team\n                """.formatted(code));\n    }\n\n    public void sendVerificationCode(String recipient, String code) {\n        sendCode(recipient, code, "NexDrive - Email Verification", """\n                Hello,\n\n                Welcome to NexDrive!\n\n                Your email verification OTP is: %s\n\n                This OTP is valid for 5 minutes.\n\n                Please do not share this OTP with anyone.\n\n                If you did not request this verification, please ignore this email.\n\n                Regards,\n                NexDrive Team\n                """.formatted(code));\n    }\n\n    private void sendCode(String recipient, String code, String subject, String body) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        if (mailSender == null || fromAddress.isBlank()) {
            log.error("OTP email delivery is unavailable: SMTP sender or SMTP_FROM is not configured");
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured. Check the Auth-Service SMTP environment variables."
            );
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("NexDrive - Email Verification");
        message.setText("""
                Hello,

                Welcome to NexDrive!

                Your email verification OTP is: %s

                This OTP is valid for 5 minutes.

                Please do not share this OTP with anyone.

                If you did not request this verification, please ignore this email.

                Regards,
                NexDrive Team
                """.formatted(code));

        try {
            mailSender.send(message);
            log.info("NexDrive verification email accepted by the configured SMTP server");
        } catch (RuntimeException exception) {
            // Do not log the recipient, OTP, SMTP credentials, or message body.
            log.error("NexDrive verification email could not be submitted to SMTP", exception);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the verification email. Check the Auth-Service logs and try again."
            );
        }
    }
}
