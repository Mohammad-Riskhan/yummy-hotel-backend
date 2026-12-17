package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.UserResponse;
import com.riskhan.yummy_pos._bk.entity.User;

@Component
public class UserMapper {

	public UserResponse toResponse(User user) {
		return new UserResponse(user.getId(), user.getUsername(), user.getFullName(), user.getRole(),
				user.isActive(), user.isMustChangePassword());
	}

}
