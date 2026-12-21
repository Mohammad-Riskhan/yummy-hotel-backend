package com.riskhan.yummy_pos._bk.security;

import java.nio.charset.StandardCharsets;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.exception.InvalidInputException;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PasswordHasher {

	/** BCrypt cannot use more than 72 bytes. Sinhala and Tamil letters take 3 bytes each. */
	private static final int MAX_BYTES = 72;

	private final PasswordEncoder passwordEncoder;

	public String hash(String fieldName, String rawPassword) {
		if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			throw new InvalidInputException(fieldName, "Password is too long.");
		}
		return passwordEncoder.encode(rawPassword);
	}

	public boolean matches(String rawPassword, String hash) {
		return passwordEncoder.matches(rawPassword, hash);
	}

}
