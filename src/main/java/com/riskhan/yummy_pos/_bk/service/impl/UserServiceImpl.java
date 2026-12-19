package com.riskhan.yummy_pos._bk.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.CreateUserRequest;
import com.riskhan.yummy_pos._bk.dto.request.ResetPasswordRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateUserRequest;
import com.riskhan.yummy_pos._bk.dto.response.UserResponse;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.UserMapper;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.PasswordHasher;
import com.riskhan.yummy_pos._bk.service.RefreshTokenService;
import com.riskhan.yummy_pos._bk.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

	private final UserRepository userRepository;
	private final RefreshTokenService refreshTokenService;
	private final PasswordHasher passwordHasher;
	private final UserMapper userMapper;

	@Override
	@Transactional(readOnly = true)
	public List<UserResponse> findAll() {
		return userRepository.findAllByOrderByFullNameAsc().stream().map(userMapper::toResponse).toList();
	}

	@Override
	@Transactional
	public UserResponse create(CreateUserRequest request) {
		if (userRepository.existsByUsername(request.username())) {
			throw new ConflictException("username", "This username is already used.");
		}
		User user = new User();
		user.setUsername(request.username());
		user.setFullName(request.fullName().trim());
		user.setRole(request.role());
		user.setPasswordHash(passwordHasher.hash("password", request.password()));
		return userMapper.toResponse(userRepository.save(user));
	}

	@Override
	@Transactional
	public UserResponse update(Long id, UpdateUserRequest request) {
		// Lock the admins before reading the user, so the last-admin check uses current data.
		List<User> activeAdmins = userRepository.findActiveByRoleForUpdate(Role.ADMIN);
		User user = findUser(id);
		boolean staysAdmin = request.active() && request.role() == Role.ADMIN;
		if (!staysAdmin && activeAdmins.size() == 1 && activeAdmins.get(0).getId().equals(id)) {
			throw new ConflictException(ErrorCode.LAST_ADMIN, "The last active admin must stay active and keep the admin role.");
		}
		user.setFullName(request.fullName().trim());
		user.setRole(request.role());
		user.setActive(request.active());
		if (!request.active()) {
			refreshTokenService.revokeAll(id);
		}
		return userMapper.toResponse(user);
	}

	@Override
	@Transactional
	public void resetPassword(Long id, ResetPasswordRequest request) {
		User user = findUser(id);
		user.setPasswordHash(passwordHasher.hash("newPassword", request.newPassword()));
		user.setMustChangePassword(true);
		user.setFailedAttempts(0);
		user.setLockedUntil(null);
		refreshTokenService.revokeAll(id);
	}

	private User findUser(Long id) {
		return userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found."));
	}

}
