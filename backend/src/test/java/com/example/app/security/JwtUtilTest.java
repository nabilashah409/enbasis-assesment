package com.example.app.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "test-secret-at-least-32-chars-for-hs256-key";
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, 3600_000L);
    }

    @Test
    void generate_returnsNonEmptyToken() {
        String token = jwtUtil.generate("alice");
        assertThat(token).isNotBlank();
    }

    @Test
    void getUsername_returnsSubjectFromGeneratedToken() {
        String token = jwtUtil.generate("bob");
        assertThat(jwtUtil.getUsername(token)).isEqualTo("bob");
    }

    @Test
    void validate_returnsTrueForValidToken() {
        String token = jwtUtil.generate("charlie");
        assertThat(jwtUtil.validate(token)).isTrue();
    }

    @Test
    void validate_returnsFalseForInvalidToken() {
        assertThat(jwtUtil.validate("invalid.jwt.token")).isFalse();
    }

    @Test
    void validate_returnsFalseForInvalidString() {
        assertThat(jwtUtil.validate("")).isFalse();
        assertThat(jwtUtil.validate("not.a.valid.jwt")).isFalse();
    }
}
