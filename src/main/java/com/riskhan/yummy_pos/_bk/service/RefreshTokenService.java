package com.riskhan.yummy_pos._bk.service;

import com.riskhan.yummy_pos._bk.entity.User;

public interface RefreshTokenService {

	/** Returns the raw token. Only its hash is stored. */
	String create(Long userId);

	/** Returns the active user who owns a valid token. */
	User findUser(String rawToken);

	void revoke(String rawToken);

	void revokeAll(Long userId);

}
