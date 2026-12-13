package com.hdev.Storage_Service.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class InternalAuthFilterTest {

    private static final String EXPECTED_TOKEN = "test-internal-token";

    private InternalAuthFilter filter;

    @BeforeEach
    void setUp() {
        filter = new InternalAuthFilter(EXPECTED_TOKEN);
    }

    @Test
    void rejectsRequestWhenInternalTokenIsMissing() throws Exception {
        MockHttpServletRequest request = request("/internal/objects/" + java.util.UUID.randomUUID());
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainInvoked = new AtomicBoolean();

        filter.doFilter(request, response, trackingChain(chainInvoked));

        assertEquals(401, response.getStatus());
        assertFalse(chainInvoked.get());
        assertTrue(response.getContentAsString().contains("Unauthorized"));
    }

    @Test
    void rejectsRequestWhenInternalTokenIsIncorrect() throws Exception {
        MockHttpServletRequest request = request("/internal/objects/" + java.util.UUID.randomUUID());
        request.addHeader("X-Internal-Token", "attacker-controlled-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainInvoked = new AtomicBoolean();

        filter.doFilter(request, response, trackingChain(chainInvoked));

        assertEquals(401, response.getStatus());
        assertFalse(chainInvoked.get());
    }

    @Test
    void allowsRequestWhenInternalTokenMatches() throws Exception {
        MockHttpServletRequest request = request("/internal/objects/" + java.util.UUID.randomUUID());
        request.addHeader("X-Internal-Token", EXPECTED_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainInvoked = new AtomicBoolean();

        filter.doFilter(request, response, trackingChain(chainInvoked));

        assertEquals(200, response.getStatus());
        assertTrue(chainInvoked.get());
    }

    @Test
    void doesNotApplyInternalTokenRequirementToOtherPaths() throws Exception {
        MockHttpServletRequest request = request("/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainInvoked = new AtomicBoolean();

        filter.doFilter(request, response, trackingChain(chainInvoked));

        assertEquals(200, response.getStatus());
        assertTrue(chainInvoked.get());
    }

    @Test
    void rejectsBlankConfiguredInternalToken() {
        assertThrows(
                IllegalStateException.class,
                () -> new InternalAuthFilter(" ")
        );
    }

    private static MockHttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        request.setServletPath(path);
        return request;
    }

    private static FilterChain trackingChain(AtomicBoolean invoked) {
        return (request, response) -> invoked.set(true);
    }
}
