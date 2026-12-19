package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.CreateUserRequest;
import com.riskhan.yummy_pos._bk.dto.request.ResetPasswordRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateUserRequest;
import com.riskhan.yummy_pos._bk.dto.response.UserResponse;

public interface UserService {

	List<UserResponse> findAll();

	UserResponse create(CreateUserRequest request);

	UserResponse update(Long id, UpdateUserRequest request);

	void resetPassword(Long id, ResetPasswordRequest request);

}
