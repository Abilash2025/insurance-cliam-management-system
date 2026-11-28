
package com.icms.auth.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.icms.auth.entity.RefreshToken;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    // Lock the token row while processing a refresh request.
    // Helps prevent concurrent requests from rotating the same token.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT rt
        FROM RefreshToken rt
        WHERE rt.tokenHash = :tokenHash
    """)
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    // Find all active tokens belonging to a session.
    List<RefreshToken> findAllByTokenFamilyIdAndRevokedAtIsNull(
            UUID tokenFamilyId
    );

    // Find all active sessions belonging to a user.
    List<RefreshToken> findAllByUser_IdAndRevokedAtIsNull(
            Long userId
    );
}
