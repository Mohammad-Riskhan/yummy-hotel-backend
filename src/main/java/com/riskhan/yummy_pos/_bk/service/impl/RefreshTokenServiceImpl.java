package com.riskhan.yummy_pos._bk.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.config.AppProperties;
import com.riskhan.yummy_pos._bk.entity.RefreshToken;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.UnauthorizedException;
import com.riskhan.yummy_pos._bk.repository.RefreshTokenRepository;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.service.RefreshTokenService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

	private static final SecureRandom RANDOM = new SecureRandom();

	private final RefreshTokenRepository refreshTokenRepository;
	private final UserRepository userRepository;
	private final AppProperties properties;

	@Override
	@Transactional
	public String create(Long userId) {
		Instant now = Instant.now();
		refreshTokenRepository.deleteExpired(now);

		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

		RefreshToken token = new RefreshToken();
		token.setUser(userRepository.getReferenceById(userId));
		token.setTokenHash(hash(rawToken));
		token.setCreatedAt(now);
		token.setExpiresAt(now.plus(Duration.ofHours(properties.jwt().refreshHours())));
		refreshTokenRepository.save(token);
		return rawToken;
	}

	@Override
	@Transactional(readOnly = true)
	public User findUser(String rawToken) {
		if (rawToken == null) {
			throw expired();
		}
		return refreshTokenRepository.findByTokenHash(hash(rawToken))
				.filter(token -> token.getExpiresAt().isAfter(Instant.now()))
				.map(RefreshToken::getUser)
				.filter(User::isActive)
				.orElseThrow(this::expired);
	}

	@Override
	@Transactional
	public void revoke(String rawToken) {
		if (rawToken != null) {
			refreshTokenRepository.deleteByTokenHash(hash(rawToken));
		}
	}

	@Override
	@Transactional
	public void revokeAll(Long userId) {
		refreshTokenRepository.deleteByUserId(userId);
	}

	private UnauthorizedException expired() {
		return new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Please log in to continue.");
	}

	private static String hash(String rawToken) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
