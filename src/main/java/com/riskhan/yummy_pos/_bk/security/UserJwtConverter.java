package com.riskhan.yummy_pos._bk.security;

import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** Loads the user on every request, so role changes and deactivation work immediately. */
@Component
@RequiredArgsConstructor
public class UserJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

	private final UserRepository userRepository;

	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		User user = userRepository.findById(Long.valueOf(jwt.getSubject()))
				.filter(User::isActive)
				.orElseThrow(() -> new InvalidBearerTokenException("User is not active"));
		AuthUser principal = new AuthUser(user.getId(), user.getUsername(), user.getRole(),
				user.isMustChangePassword());
		List<GrantedAuthority> authorities = user.isMustChangePassword()
				? List.of()
				: List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
		return UsernamePasswordAuthenticationToken.authenticated(principal, jwt, authorities);
	}

}
