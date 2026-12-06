package com.connectx.security;

import com.connectx.entity.User;
import com.connectx.enums.UserStatus;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-only-secret-key-at-least-32-characters-long-12345";

    private UserPrincipal createPrincipal() {
        User user = new User();
        user.setId(7L);
        user.setUsername("jwt_user");
        user.setEmail("jwt@connectx.dev");
        user.setPassword("hashed");
        user.setStatus(UserStatus.ONLINE);
        return new UserPrincipal(user);
    }

    @Test
    void generatesAndValidatesTokenClaims() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        UserPrincipal principal = createPrincipal();

        String token = jwtService.generateToken(principal);
        assertEquals("jwt@connectx.dev", jwtService.extractEmail(token));
        assertEquals(7L, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token, principal));
    }

    @Test
    void rejectsExpiredAndTamperedTokens() {
        UserPrincipal principal = createPrincipal();
        JwtService expiredService = new JwtService(TEST_SECRET, -1000L);
        String expiredToken = expiredService.generateToken(principal);

        assertThrows(ExpiredJwtException.class, () -> expiredService.extractEmail(expiredToken));

        JwtService validService = new JwtService(TEST_SECRET, 60_000L);
        String token = validService.generateToken(principal);
        JwtService otherSecretService = new JwtService("another-secret-key-that-is-also-over-32-chars", 60_000L);
        assertThrows(SignatureException.class, () -> otherSecretService.extractEmail(token));
    }
}
