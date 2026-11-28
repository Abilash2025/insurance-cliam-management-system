package com.icms.auth.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.icms.auth.entity.RefreshToken;
import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.exception.InvalidRefreshTokenException;
import com.icms.auth.exception.RefreshTokenReuseException;
import com.icms.auth.repository.RefreshTokenRepository;
import com.icms.auth.repository.UserRepository;
import com.icms.auth.service.RefreshTokenService;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(RefreshTokenService.class)
class RefreshTokenServiceIntegrationTest {

	@Autowired
	private RefreshTokenService refreshTokenService;

	@Autowired
	private RefreshTokenRepository refreshTokenRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private EntityManager entityManager;

	private User createUser() {
		User user = new User();

		user.setEmail("refresh-test-" + UUID.randomUUID() + "@icms.com");
		user.setPasswordHash("test-password-hash");
		user.setRole(Role.CUSTOMER);
		user.setEnabled(true);

		return userRepository.saveAndFlush(user);
	}

	private String hashToken(String rawToken) throws Exception {
		MessageDigest digest = MessageDigest.getInstance("SHA-256");

		byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));

		return HexFormat.of().formatHex(hash);
	}

	@Test
	void createTokenPersistsOnlyHashedToken() throws Exception {

		User user = createUser();

		RefreshTokenService.IssuedRefreshToken issuedToken = refreshTokenService.createToken(user);

		entityManager.flush();
		entityManager.clear();

		List<RefreshToken> tokens = findTokensForFamily(issuedToken.tokenFamilyId());

		assertThat(tokens).hasSize(1);

		RefreshToken persistedToken = tokens.get(0);

		assertThat(issuedToken.rawToken()).isNotBlank();
		assertThat(persistedToken.getTokenHash()).isEqualTo(hashToken(issuedToken.rawToken()));

		assertThat(persistedToken.getTokenHash()).isNotEqualTo(issuedToken.rawToken());

		assertThat(persistedToken.getTokenFamilyId()).isEqualTo(issuedToken.tokenFamilyId());

		assertThat(persistedToken.getUser().getId()).isEqualTo(user.getId());

		assertThat(
		        ChronoUnit.MICROS.between(
		                issuedToken.expiresAt(),
		                persistedToken.getExpiresAt()
		        )
		).isBetween(-1L, 1L);
		
		assertThat(persistedToken.getRevokedAt()).isNull();
		assertThat(persistedToken.getReplacedByTokenHash()).isNull();
	}

	@Test
	void rotateTokenRevokesOldTokenAndPersistsReplacement() throws Exception {

		User user = createUser();

		RefreshTokenService.IssuedRefreshToken originalToken = refreshTokenService.createToken(user);

		RefreshTokenService.IssuedRefreshToken rotatedToken = refreshTokenService.rotateToken(originalToken.rawToken());

		entityManager.flush();
		entityManager.clear();

		List<RefreshToken> tokens = findTokensForFamily(rotatedToken.tokenFamilyId());

		assertThat(tokens).hasSize(2);

		String originalHash = hashToken(originalToken.rawToken());
		String replacementHash = hashToken(rotatedToken.rawToken());

		RefreshToken oldToken = tokens.stream().filter(token -> token.getTokenHash().equals(originalHash)).findFirst()
				.orElseThrow();

		RefreshToken newToken = tokens.stream().filter(token -> token.getTokenHash().equals(replacementHash))
				.findFirst().orElseThrow();

		assertThat(oldToken.getRevokedAt()).isNotNull();
		assertThat(oldToken.getReplacedByTokenHash()).isEqualTo(replacementHash);

		assertThat(newToken.getRevokedAt()).isNull();
		assertThat(newToken.getReplacedByTokenHash()).isNull();

		assertThat(newToken.getTokenFamilyId()).isEqualTo(originalToken.tokenFamilyId());

		assertThat(rotatedToken.tokenFamilyId()).isEqualTo(originalToken.tokenFamilyId());

		assertThat(ChronoUnit.MICROS.between(
				newToken.getExpiresAt(), originalToken.expiresAt())
			).isBetween(-1L, 1L);
		
		assertThat(rotatedToken.expiresAt()).isEqualTo(originalToken.expiresAt());
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void reusingRotatedTokenRevokesEntireFamilyAndCommits() throws Exception {

		User user = createUser();

		RefreshTokenService.IssuedRefreshToken originalToken = refreshTokenService.createToken(user);

		RefreshTokenService.IssuedRefreshToken rotatedToken = refreshTokenService.rotateToken(originalToken.rawToken());

		UUID familyId = originalToken.tokenFamilyId();

		assertThat(refreshTokenRepository.findAllByTokenFamilyIdAndRevokedAtIsNull(familyId)).hasSize(1);

		assertThrows(RefreshTokenReuseException.class,
				() -> refreshTokenService.validateAndGetContext(originalToken.rawToken()));

		// Verify the family revocation was committed despite the exception.
		List<RefreshToken> activeTokens = refreshTokenRepository.findAllByTokenFamilyIdAndRevokedAtIsNull(familyId);

		assertThat(activeTokens).isEmpty();

		List<RefreshToken> familyTokens = refreshTokenRepository.findAll().stream()
				.filter(token -> token.getTokenFamilyId().equals(familyId)).toList();

		assertThat(familyTokens).hasSize(2);
		assertThat(familyTokens).allMatch(token -> token.getRevokedAt() != null);

		assertThat(familyTokens).extracting(RefreshToken::getTokenHash).contains(hashToken(originalToken.rawToken()),
				hashToken(rotatedToken.rawToken()));
	}

	@Test
	void expiredRefreshTokenIsRejected() {

		User user = createUser();

		RefreshTokenService.IssuedRefreshToken issuedToken = refreshTokenService.createToken(user);

		RefreshToken token = findTokensForFamily(
		        issuedToken.tokenFamilyId()
		).get(0);

		token.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(10));

		entityManager.flush();
		entityManager.clear();

		assertThatThrownBy(() ->
		        refreshTokenService.validateAndGetContext(issuedToken.rawToken())
		).isInstanceOf(InvalidRefreshTokenException.class);
	}

	@Test
	void revokedRefreshTokenIsRejected() {

		User user = createUser();

		RefreshTokenService.IssuedRefreshToken issuedToken = refreshTokenService.createToken(user);

		RefreshToken token = findTokensForFamily(issuedToken.tokenFamilyId()).get(0);

		token.setRevokedAt(LocalDateTime.now());
		
		entityManager.flush();
		entityManager.clear();
		
		assertThatThrownBy(() -> refreshTokenService.validateAndGetContext(issuedToken.rawToken()))
				.isInstanceOf(InvalidRefreshTokenException.class);

	}

	private List<RefreshToken> findTokensForFamily(UUID familyId) {
		return refreshTokenRepository.findAll().stream().filter(token -> token.getTokenFamilyId().equals(familyId))
				.toList();
	}
}
