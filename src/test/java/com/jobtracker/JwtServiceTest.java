package com.jobtracker;

import com.jobtracker.security.JwtService;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plain unit tests: no Spring needed, so they run in milliseconds. */
class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("this-is-a-test-secret-with-at-least-32-bytes!!".getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("a-completely-different-secret-of-32-bytes!!".getBytes());

    @Test
    void tokenRoundTripReturnsTheEmail() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken("ritesh@example.com");

        assertTrue(service.isValid(token));
        assertEquals("ritesh@example.com", service.extractEmail(token));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService service = new JwtService(SECRET, -1_000);
        String token = service.generateToken("ritesh@example.com");

        assertFalse(service.isValid(token));
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = new JwtService(OTHER_SECRET, 60_000).generateToken("ritesh@example.com");

        assertFalse(new JwtService(SECRET, 60_000).isValid(token));
    }

    @Test
    void garbageIsRejected() {
        JwtService service = new JwtService(SECRET, 60_000);

        assertFalse(service.isValid("not.a.jwt"));
        assertFalse(service.isValid(""));
        assertThrows(Exception.class, () -> service.extractEmail("not.a.jwt"));
    }
}
