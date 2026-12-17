package com.riskhan.yummy_pos._bk.dto.response;

import com.riskhan.yummy_pos._bk.enums.Role;

public record UserResponse(Long id, String username, String fullName, Role role, boolean active,
		boolean mustChangePassword) {
}
