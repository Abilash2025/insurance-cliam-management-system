
package com.icms.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.icms.auth.entity.RefreshToken;
import com.icms.auth.entity.User;
import com.icms.auth.exception.InvalidRefreshTokenException;
import com.icms.auth.exception.RefreshTokenReuseException;
import com.icms.auth.repository.RefreshTokenRepository;

@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTE_LENGTH = 64;

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshTokenExpiration;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${refresh-token-expiration}")
            long refreshTokenExpiration
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenExpiration = refreshTokenExpiration;
    }

    // Creates a refresh token for a new login session.
    @Transactional
    public IssuedRefreshToken createToken(User user) {

        String rawToken = generateRawToken();
        String tokenHash = hashToken(rawToken);

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime expiresAt =
                now.plusNanos(refreshTokenExpiration * 1_000_000L);

        UUID tokenFamilyId = UUID.randomUUID();

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setUser(user);
        refreshToken.setTokenHash(tokenHash);
        refreshToken.setTokenFamilyId(tokenFamilyId);
        refreshToken.setExpiresAt(expiresAt);

        refreshTokenRepository.save(refreshToken);

        return new IssuedRefreshToken(
                rawToken,
                tokenFamilyId,
                expiresAt,
                user.getId()
        );
    }
    
 // Validates an existing refresh token and retrieves its session context.
 // The pessimistic lock remains held by the calling transaction.
 @Transactional(noRollbackFor = RefreshTokenReuseException.class)
 public RefreshTokenContext validateAndGetContext(String rawToken) {

     String tokenHash = hashToken(rawToken);

     RefreshToken existingToken = refreshTokenRepository
             .findByTokenHashForUpdate(tokenHash)
             .orElseThrow(InvalidRefreshTokenException::new);

     // A previously rotated token is being reused.
     if (existingToken.getReplacedByTokenHash() != null) {

         revokeSessionInternal(existingToken.getTokenFamilyId());

         // Preserve family revocation despite the exception.
         throw new RefreshTokenReuseException();
     }

     LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

     if (existingToken.getRevokedAt() != null
             || !existingToken.getExpiresAt().isAfter(now)) {

         throw new InvalidRefreshTokenException();
     }

     return new RefreshTokenContext(
             existingToken.getUser().getId(),
             existingToken.getTokenFamilyId()
     );
 }

    // Validates and rotates an existing refresh token.
    @Transactional(noRollbackFor = RefreshTokenReuseException.class)
    public IssuedRefreshToken rotateToken(String rawToken) {

        String tokenHash = hashToken(rawToken);

        RefreshToken existingToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(InvalidRefreshTokenException::new);

        // A previously rotated token is being reused.
        if (existingToken.getReplacedByTokenHash() != null) {

            revokeSessionInternal(
                    existingToken.getTokenFamilyId()
            );

            // This exception does not roll back the family revocation.
            throw new RefreshTokenReuseException();
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        if (existingToken.getRevokedAt() != null
                || !existingToken.getExpiresAt().isAfter(now)) {

            throw new InvalidRefreshTokenException();
        }

        String newRawToken = generateRawToken();
        String newTokenHash = hashToken(newRawToken);

        // Mark the previous token as rotated.
        existingToken.setRevokedAt(now);
        existingToken.setReplacedByTokenHash(newTokenHash);

        refreshTokenRepository.save(existingToken);

        // Create the replacement in the same token family.
        RefreshToken replacement = new RefreshToken();

        replacement.setUser(existingToken.getUser());
        replacement.setTokenHash(newTokenHash);
        replacement.setTokenFamilyId(
                existingToken.getTokenFamilyId()
        );

        // Preserve the original session expiration.
        replacement.setExpiresAt(existingToken.getExpiresAt());

        refreshTokenRepository.save(replacement);

        return new IssuedRefreshToken(
                newRawToken,
                existingToken.getTokenFamilyId(),
                existingToken.getExpiresAt(),
                existingToken.getUser().getId()
        );
    }
    
 // Revokes the entire session associated with a refresh token.
    @Transactional
    public void revokeSessionByToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(rawToken);

        RefreshToken existingToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElse(null);

        // Logout should remain idempotent for unknown tokens.
        if (existingToken == null) {
            return;
        }

        revokeSessionInternal(existingToken.getTokenFamilyId());
    }

    // Revokes all active tokens belonging to one session.
    @Transactional
    public void revokeSession(UUID tokenFamilyId) {
        revokeSessionInternal(tokenFamilyId);
    }

    // Revokes every active session belonging to a user.
    @Transactional
    public void revokeAllForUser(Long userId) {

        List<RefreshToken> activeTokens =
                refreshTokenRepository
                        .findAllByUser_IdAndRevokedAtIsNull(userId);

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        activeTokens.forEach(token -> token.setRevokedAt(now));

        refreshTokenRepository.saveAll(activeTokens);
    }

    private void revokeSessionInternal(UUID tokenFamilyId) {

        List<RefreshToken> activeTokens =
                refreshTokenRepository
                        .findAllByTokenFamilyIdAndRevokedAtIsNull(
                                tokenFamilyId
                        );

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        activeTokens.forEach(token -> token.setRevokedAt(now));

        refreshTokenRepository.saveAll(activeTokens);
    }

    private String generateRawToken() {

        byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];

        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String rawToken) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8)
            );

            return java.util.HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }

    public record IssuedRefreshToken(
            String rawToken,
            UUID tokenFamilyId,
            LocalDateTime expiresAt,
            Long userId
    ) {
    }
    
    public record RefreshTokenContext(
            Long userId,
            UUID tokenFamilyId
    ) {
    }
}
