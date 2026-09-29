package com.dalchini.auth.service;

import com.dalchini.auth.entity.RefreshToken;
import com.dalchini.auth.repository.RefreshTokenRepository;
import com.dalchini.common.exception.UnauthorizedException;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    @Value("${app.jwt.refresh-token-expiry:604800000}")
    private long refreshTokenExpiryMs;

    public RefreshToken createRefreshToken(Long userId) {
        return createRefreshTokenWithFamily(userId, UUID.randomUUID().toString());
    }

    private RefreshToken createRefreshTokenWithFamily(Long userId, String familyId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        String token = UUID.randomUUID().toString();
        String tokenHash = hashToken(token);

        LocalDateTime expiresAt = LocalDateTime.now().plusNanos(refreshTokenExpiryMs * 1000000);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(tokenHash);
        refreshToken.setFamilyId(familyId);
        refreshToken.setExpiresAt(expiresAt);
        refreshToken.setRevoked(false);

        refreshTokenRepository.save(refreshToken);
        
        // Return a dummy object with the raw token so the client can use it
        RefreshToken result = new RefreshToken();
        result.setTokenHash(token); // Store raw token temporarily to return to client
        result.setFamilyId(familyId);
        result.setUser(user);
        return result;
    }

    @Transactional
    public RefreshToken rotateRefreshToken(String rawToken) {
        String tokenHash = hashToken(rawToken);
        Optional<RefreshToken> tokenOpt = refreshTokenRepository.findByTokenHash(tokenHash);

        if (tokenOpt.isEmpty()) {
            throw new UnauthorizedException("Invalid refresh token");
        }

        RefreshToken oldToken = tokenOpt.get();

        // If the token is already revoked, it's a reuse attack!
        if (oldToken.isRevoked()) {
            log.warn("Refresh token reuse detected for family: {}", oldToken.getFamilyId());
            revokeTokenFamily(oldToken.getFamilyId());
            throw new UnauthorizedException("Invalid refresh token. Please login again.");
        }

        // Validate expiry
        if (oldToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            oldToken.setRevoked(true);
            oldToken.setRevokedAt(LocalDateTime.now());
            refreshTokenRepository.save(oldToken);
            throw new UnauthorizedException("Refresh token was expired. Please make a new signin request");
        }

        // Revoke the old token
        oldToken.setRevoked(true);
        oldToken.setRevokedAt(LocalDateTime.now());
        
        // Create new token in the same family
        RefreshToken newToken = createRefreshTokenWithFamily(oldToken.getUser().getId(), oldToken.getFamilyId());
        
        oldToken.setReplacedByHash(hashToken(newToken.getTokenHash()));
        refreshTokenRepository.save(oldToken);

        return newToken;
    }

    @Transactional
    public void revokeToken(String rawToken) {
        if (rawToken == null) return;
        String tokenHash = hashToken(rawToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            token.setRevokedAt(LocalDateTime.now());
            refreshTokenRepository.save(token);
        });
    }

    @Transactional
    public void revokeTokenFamily(String familyId) {
        refreshTokenRepository.revokeTokenFamily(familyId);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encodedhash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }
}
