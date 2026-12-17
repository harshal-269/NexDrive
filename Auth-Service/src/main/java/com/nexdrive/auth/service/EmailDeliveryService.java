
package com.nexdrive.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Service
public class EmailDeliveryService {

    private static final Logger log =
            LoggerFactory.getLogger(EmailDeliveryService.class);

    private final RestClient restClient;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String fromAddress;

    public EmailDeliveryService(
            @Value("${nexdrive.email.gmail.client-id:}") String clientId,
            @Value("${nexdrive.email.gmail.client-secret:}") String clientSecret,
            @Value("${nexdrive.email.gmail.refresh-token:}") String refreshToken,
            @Value("${nexdrive.email.from:}") String fromAddress
    ) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        this.fromAddress = fromAddress;

        this.restClient = RestClient.builder().build();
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

        if (isMissing(clientId)
                || isMissing(clientSecret)
                || isMissing(refreshToken)
                || isMissing(fromAddress)) {

            log.error("Gmail email delivery is not configured.");

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured."
            );
        }

        if (recipient == null || recipient.isBlank()
                || recipient.contains("\r") || recipient.contains("\n")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid recipient email address."
            );
        }

        try {
            String accessToken = generateAccessToken();
            String rawMessage = createRawMessage(recipient, subject, body);

            Map<String, String> payload = Map.of("raw", rawMessage);

            restClient.post()
                    .uri("https://gmail.googleapis.com/gmail/v1/users/me/messages/send")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            log.info("NexDrive email successfully accepted by Gmail API.");

        } catch (RestClientResponseException exception) {
            log.error(
                    "Gmail API email request failed. HTTP status: {}",
                    exception.getStatusCode().value()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email. Please try again later."
            );

        } catch (RuntimeException exception) {
            log.error(
                    "Unexpected error while sending email through Gmail API: {}",
                    exception.getClass().getSimpleName()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email. Please try again later."
            );
        }
    }

    private String generateAccessToken() {

        MultiValueMap<String, String> formData =
                new LinkedMultiValueMap<>();

        formData.add("client_id", clientId);
        formData.add("client_secret", clientSecret);
        formData.add("refresh_token", refreshToken);
        formData.add("grant_type", "refresh_token");

        Map<?, ?> response = restClient.post()
                .uri("https://oauth2.googleapis.com/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formData)
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("access_token") == null) {
            throw new IllegalStateException(
                    "Google did not return an access token."
            );
        }

        return response.get("access_token").toString();
    }

    private String createRawMessage(
            String recipient,
            String subject,
            String body
    ) {
        String mimeMessage = """
                From: NexDrive <%s>
                To: <%s>
                Subject: %s
                MIME-Version: 1.0
                Content-Type: text/plain; charset=UTF-8
                Content-Transfer-Encoding: 8bit

                %s
                """.formatted(fromAddress, recipient, subject, body);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        mimeMessage.getBytes(StandardCharsets.UTF_8)
                );
    }

    private boolean isMissing(String value) {
        return value == null || value.isBlank();
    }
}
