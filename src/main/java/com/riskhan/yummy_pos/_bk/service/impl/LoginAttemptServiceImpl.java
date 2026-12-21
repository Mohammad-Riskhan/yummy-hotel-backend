package com.riskhan.yummy_pos._bk.service.impl;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.UnauthorizedException;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.PasswordHasher;
import com.riskhan.yummy_pos._bk.service.LoginAttemptService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LoginAttemptServiceImpl implements LoginAttemptService {

	private static final int MAX_ATTEMPTS = 5;
	private static final Duration LOCK_TIME = Duration.ofMinutes(5);

	private final UserRepository userRepository;
	private final PasswordHasher passwordHasher;

	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = UnauthorizedException.class)
	public User verify(String username, String password) {
		User user = userRepository.findByUsernameForUpdate(username.trim())
				.filter(User::isActive)
				.orElseThrow(this::invalid);

		if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
			throw locked();
		}
		if (!passwordHasher.matches(password, user.getPasswordHash())) {
			user.setFailedAttempts(user.getFailedAttempts() + 1);
			if (user.getFailedAttempts() >= MAX_ATTEMPTS) {
				user.setFailedAttempts(0);
				user.setLockedUntil(Instant.now().plus(LOCK_TIME));
				throw locked();
			}
			throw invalid();
		}
		user.setFailedAttempts(0);
		user.setLockedUntil(null);
		return user;
	}

	private UnauthorizedException invalid() {
		return new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS, "Wrong username or password.");
	}

	private UnauthorizedException locked() {
		return new UnauthorizedException(ErrorCode.ACCOUNT_LOCKED,
				"Too many wrong passwords. Try again in 5 minutes.");
	}

}
