package com.dalchini.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private final String secret = "dalchiniSuperSecretKeyThatIsAtLeast256BitsLongForHMACSHA256!";

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret", secret);
        ReflectionTestUtils.setField(jwtTokenProvider, "accessTokenExpiryMs", 900000L);
        jwtTokenProvider.init();
    }

    @Test
    @DisplayName("generateAccessToken creates valid token and extracts claims accurately")
    void testGenerateAndValidateToken() {
        Long userId = 42L;
        String email = "customer@dalchini.com";
        String role = "CUSTOMER";

        String token = jwtTokenProvider.generateAccessToken(userId, email, role);
        assertThat(token).isNotBlank();

        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUserIdFromToken(token)).isEqualTo(userId);
        assertThat(jwtTokenProvider.getEmailFromToken(token)).isEqualTo(email);
        assertThat(jwtTokenProvider.getRoleFromToken(token)).isEqualTo(role);
    }

    @Test
    @DisplayName("validateToken returns false for malformed or tampered token")
    void testInvalidToken() {
        assertThat(jwtTokenProvider.validateToken("invalid.jwt.token")).isFalse();
        assertThat(jwtTokenProvider.validateToken("")).isFalse();
    }

    @Test
    @DisplayName("validateToken returns false for expired token")
    void testExpiredToken() {
        JwtTokenProvider shortLivedProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(shortLivedProvider, "jwtSecret", secret);
        ReflectionTestUtils.setField(shortLivedProvider, "accessTokenExpiryMs", -1000L); // already expired
        shortLivedProvider.init();

        String expiredToken = shortLivedProvider.generateAccessToken(1L, "user@dalchini.com", "ADMIN");
        assertThat(shortLivedProvider.validateToken(expiredToken)).isFalse();
    }
}
