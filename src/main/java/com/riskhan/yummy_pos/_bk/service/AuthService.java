package com.riskhan.yummy_pos._bk.service;

import com.riskhan.yummy_pos._bk.dto.request.ChangePasswordRequest;
import com.riskhan.yummy_pos._bk.dto.request.LoginRequest;
import com.riskhan.yummy_pos._bk.dto.response.AuthResponse;
import com.riskhan.yummy_pos._bk.dto.response.UserResponse;

public interface AuthService {

	/** The refresh token goes into a cookie, so it is kept apart from the response body. */
	record LoginResult(AuthResponse response, String refreshToken) {
	}

	LoginResult login(LoginRequest request);

	AuthResponse refresh(String refreshToken);

	void logout(String refreshToken);

	UserResponse me(Long userId);

	void changePassword(Long userId, ChangePasswordRequest request);

}
