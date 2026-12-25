package com.growfin.taskmanager.security;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void acceptsValidSignedTokenAndReadsSubjectAndRole() {
        JwtService service = service("taskmanager-local", 600);
        AuthenticatedUser user = service.validate(service.issue(7, true));
        assertEquals(7, user.userId());
        assertTrue(user.administrator());
    }

    @Test
    void rejectsExpiredToken() {
        JwtService service = service("taskmanager-local", 0);
        assertThrows(IllegalArgumentException.class, () -> service.validate(service.issue(7, false)));
    }

    @Test
    void rejectsWrongIssuer() {
        String token = service("other-issuer", 600).issue(7, false);
        assertThrows(IllegalArgumentException.class, () -> service("taskmanager-local", 600).validate(token));
    }

    @Test
    void rejectsInvalidSignatureAndMalformedToken() {
        JwtService service = service("taskmanager-local", 600);
        String[] parts = service.issue(7, false).split("\\.");
        String forged = parts[0] + "." + parts[1] + ".AAAA";
        assertThrows(IllegalArgumentException.class, () -> service.validate(forged));
        assertThrows(IllegalArgumentException.class, () -> service.validate("bad"));
    }

    @Test
    void rejectsUnsupportedAlgorithmAndNonPositiveSubject() {
        JwtService service = service("taskmanager-local", 600);
        String[] parts = service.issue(7, false).split("\\.");
        String unsupportedHeader = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class,
                () -> service.validate(unsupportedHeader + "." + parts[1] + "." + parts[2]));
        assertThrows(IllegalArgumentException.class, () -> service.validate(service.issue(0, false)));
    }

    @Test
    void rejectsShortSecretsAndWrapsTokenSerializationErrors() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService(mapper, "too-short", "taskmanager-local", 600));
        ObjectMapper brokenMapper = mock(ObjectMapper.class);
        when(brokenMapper.writeValueAsBytes(any())).thenThrow(new RuntimeException("serializer failed"));
        JwtService service = new JwtService(brokenMapper,
                "test-secret-with-at-least-thirty-two-bytes", "taskmanager-local", 600);
        assertThrows(IllegalStateException.class, () -> service.issue(1, false));
    }

    private JwtService service(String issuer, long expiration) {
        return new JwtService(mapper, "test-secret-with-at-least-thirty-two-bytes", issuer, expiration);
    }
}
