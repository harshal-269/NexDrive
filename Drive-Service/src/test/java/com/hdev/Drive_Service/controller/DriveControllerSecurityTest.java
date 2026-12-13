package com.hdev.Drive_Service.controller;

import com.hdev.Drive_Service.config.SecurityConfig;
import com.hdev.Drive_Service.model.DriveItem;
import com.hdev.Drive_Service.service.DriveService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@WebMvcTest(DriveController.class)
@Import(SecurityConfig.class)
class DriveControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DriveService driveService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rejectsRequestsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(driveService);
    }

    @Test
    void derivesListOwnerFromJwtSubjectAndIgnoresCallerSuppliedOwnerId()
            throws Exception {
        UUID authenticatedUser = UUID.randomUUID();
        UUID attackerChosenUser = UUID.randomUUID();

        when(driveService.list(null, authenticatedUser)).thenReturn(List.of());

        mockMvc.perform(get("/api/items")
                        .param("ownerId", attackerChosenUser.toString())
                        .with(jwt().jwt(token ->
                                token.subject(authenticatedUser.toString())
                        )))
                .andExpect(status().isOk());

        verify(driveService).list(null, authenticatedUser);
        verify(driveService, never()).list(null, attackerChosenUser);
    }

    @Test
    void derivesDeleteOwnerFromJwtSubject() throws Exception {
        UUID authenticatedUser = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        mockMvc.perform(delete("/api/items/{id}", itemId)
                        .with(jwt().jwt(token ->
                                token.subject(authenticatedUser.toString())
                        )))
                .andExpect(status().isNoContent());

        verify(driveService).delete(itemId, authenticatedUser);
    }

    @Test
    void rejectsMalformedBearerToken() throws Exception {
        when(jwtDecoder.decode("not-a-valid-jwt"))
                .thenThrow(new BadJwtException("Invalid token"));

        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer not-a-valid-jwt"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(driveService);
    }

    @Test
    void rejectsAuthenticatedJwtWithNonUuidSubject() throws Exception {
        mockMvc.perform(get("/api/items")
                        .with(jwt().jwt(token -> token.subject("not-a-uuid"))))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(driveService);
    }
}
