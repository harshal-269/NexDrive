
package com.nexdrive.auth.handler;

import com.nexdrive.auth.model.User;
import com.nexdrive.auth.service.GoogleAccountService;
import com.nexdrive.auth.service.OAuthCodeService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuthLoginSuccessHandler
        implements AuthenticationSuccessHandler {

    private final GoogleAccountService googleAccountService;
    private final OAuthCodeService oauthCodeService;

    public OAuthLoginSuccessHandler(
            GoogleAccountService googleAccountService,
            OAuthCodeService oauthCodeService
    ) {
        this.googleAccountService = googleAccountService;
        this.oauthCodeService = oauthCodeService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        try {
            OAuth2User principal = (OAuth2User) authentication.getPrincipal();

            User user = googleAccountService.findOrCreate(
                    principal.getAttributes()
            );

            String code = oauthCodeService.create(user);

            response.sendRedirect(
                    "http://localhost:5173/oauth/callback?code=" + code
            );

        } catch (Exception exception) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Google authentication could not be completed"
            );
        }
    }
}
