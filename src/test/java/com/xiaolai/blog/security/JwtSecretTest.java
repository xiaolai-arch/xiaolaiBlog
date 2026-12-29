package com.xiaolai.blog.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtSecretTest {
    @Test
    void rejectsRepositoryDefaultSecretInEveryProfile() {
        assertThrows(IllegalStateException.class, () ->
                new JwtTokenProvider(JwtTokenProvider.DEFAULT_DEV_SECRET, 60000));
    }

    @Test
    void acceptsAnIndependentSecretAndValidatesTokens() {
        var provider = new JwtTokenProvider("a-random-test-secret-used-only-in-this-unit-test-123456789", 60000);
        assertEquals("test", provider.parseClaims(provider.generateToken("test", "user", 0)).getSubject());
    }

    @Test
    void rejectsSecretsShorterThanTheHmacMinimum() {
        assertThrows(IllegalStateException.class, () ->
                new JwtTokenProvider("too-short", 60000));
    }
}
