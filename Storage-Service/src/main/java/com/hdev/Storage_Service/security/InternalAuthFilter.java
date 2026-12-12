
package com.hdev.Storage_Service.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalAuthFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Internal-Token";

    private final byte[] expectedToken;

    public InternalAuthFilter(
            @Value("${nexdrive.storage.internal-token}") String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "Storage internal token is not configured"
            );
        }

        this.expectedToken = token.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI()
                .startsWith("/internal/objects/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String supplied = request.getHeader(HEADER);

        if (supplied == null || !MessageDigest.isEqual(
                expectedToken,
                supplied.getBytes(StandardCharsets.UTF_8))) {

            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            response.getWriter().write(
                    "{\"status\":401,\"error\":\"Unauthorized\","
                            + "\"message\":\"Invalid internal service credentials\"}"
            );

            return;
        }

        filterChain.doFilter(request, response);
    }
}
