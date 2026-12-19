package com.riskhan.yummy_pos._bk.service;

import com.riskhan.yummy_pos._bk.entity.User;

public interface LoginAttemptService {

	/**
	 * Checks a username and password, counts failures and locks the account (AUTH-3).
	 * Runs in its own transaction, so the count is kept when the caller rolls back.
	 *
	 * @throws com.riskhan.yummy_pos._bk.exception.UnauthorizedException if the check fails
	 */
	User verify(String username, String password);

}
