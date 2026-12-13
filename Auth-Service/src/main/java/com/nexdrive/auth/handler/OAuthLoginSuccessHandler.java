package com.nexdrive.auth.handler;

import com.nexdrive.auth.model.User;
import com.nexdrive.auth.service.GoogleAccountService;
import com.nexdrive.auth.service.OAuthCodeService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

@Component
public class OAuthLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final GoogleAccountService googleAccountService;
    private final OAuthCodeService oauthCodeService;
    private final String frontendUrl;

    public OAuthLoginSuccessHandler(
            GoogleAccountService googleAccountService,
            OAuthCodeService oauthCodeService,
            @Value("${nexdrive.frontend-url}") String frontendUrl
    ) {
        this.googleAccountService = googleAccountService;
        this.oauthCodeService = oauthCodeService;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        try {
            OAuth2User principal = (OAuth2User) authentication.getPrincipal();
            User user = googleAccountService.findOrCreate(principal.getAttributes());
            String code = oauthCodeService.create(user);

            String callbackUrl = UriComponentsBuilder
                    .fromUriString(frontendUrl)
                    .path("/oauth/callback")
                    .queryParam("code", code)
                    .build()
                    .encode()
                    .toUriString();

            response.sendRedirect(callbackUrl);
        } catch (Exception exception) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Google authentication could not be completed"
            );
        }
    }
}
