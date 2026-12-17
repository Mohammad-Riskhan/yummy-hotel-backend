package com.riskhan.yummy_pos._bk.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.PasswordHasher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Creates the first admin when there are no users yet (AUTH-6). */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordHasher passwordHasher;
	private final AppProperties properties;

	@Override
	public void run(ApplicationArguments args) {
		if (userRepository.count() > 0) {
			return;
		}
		String password = properties.admin().password();
		if (password == null || password.length() < 8) {
			throw new IllegalStateException(
					"There are no users yet. Set ADMIN_PASSWORD (at least 8 characters) in local.properties to create the first admin.");
		}
		User admin = new User();
		admin.setUsername(properties.admin().username());
		admin.setFullName("Administrator");
		admin.setRole(Role.ADMIN);
		admin.setPasswordHash(passwordHasher.hash("password", password));
		userRepository.save(admin);
		log.info("Created the first admin account '{}'", admin.getUsername());
	}

}
