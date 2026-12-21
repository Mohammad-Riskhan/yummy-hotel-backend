package com.riskhan.yummy_pos._bk.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.ChangePasswordRequest;
import com.riskhan.yummy_pos._bk.dto.request.LoginRequest;
import com.riskhan.yummy_pos._bk.dto.response.AuthResponse;
import com.riskhan.yummy_pos._bk.dto.response.UserResponse;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.UserMapper;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.JwtService;
import com.riskhan.yummy_pos._bk.security.PasswordHasher;
import com.riskhan.yummy_pos._bk.service.AuthService;
import com.riskhan.yummy_pos._bk.service.LoginAttemptService;
import com.riskhan.yummy_pos._bk.service.RefreshTokenService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

	private final LoginAttemptService loginAttemptService;
	private final RefreshTokenService refreshTokenService;
	private final JwtService jwtService;
	private final UserRepository userRepository;
	private final PasswordHasher passwordHasher;
	private final UserMapper userMapper;

	@Override
	public LoginResult login(LoginRequest request) {
		User user = loginAttemptService.verify(request.username(), request.password());
		return new LoginResult(toAuthResponse(user), refreshTokenService.create(user.getId()));
	}

	@Override
	public AuthResponse refresh(String refreshToken) {
		return toAuthResponse(refreshTokenService.findUser(refreshToken));
	}

	@Override
	public void logout(String refreshToken) {
		refreshTokenService.revoke(refreshToken);
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponse me(Long userId) {
		return userMapper.toResponse(findUser(userId));
	}

	@Override
	@Transactional
	public void changePassword(Long userId, ChangePasswordRequest request) {
		User user = findUser(userId);
		if (!passwordHasher.matches(request.currentPassword(), user.getPasswordHash())) {
			throw new InvalidInputException("currentPassword", "Current password is wrong.");
		}
		if (request.newPassword().equals(request.currentPassword())) {
			throw new InvalidInputException("newPassword", "Choose a different password.");
		}
		user.setPasswordHash(passwordHasher.hash("newPassword", request.newPassword()));
		user.setMustChangePassword(false);
		refreshTokenService.revokeAll(userId);
	}

	private User findUser(Long userId) {
		return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
	}

	private AuthResponse toAuthResponse(User user) {
		return new AuthResponse(jwtService.createAccessToken(user.getId()), userMapper.toResponse(user));
	}

}
