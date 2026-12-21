package com.riskhan.yummy_pos._bk.security;

import com.riskhan.yummy_pos._bk.enums.Role;

/** The logged-in user. Use with @AuthenticationPrincipal in controllers. */
public record AuthUser(Long id, String username, Role role, boolean mustChangePassword) {
}
