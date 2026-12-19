package com.riskhan.yummy_pos._bk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.riskhan.yummy_pos._bk.security.SecurityErrorHandler;
import com.riskhan.yummy_pos._bk.security.UserJwtConverter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, UserJwtConverter userJwtConverter,
			SecurityErrorHandler errorHandler) throws Exception {
		return http
				.cors(Customizer.withDefaults())
				// Requests need the Authorization header; the only cookie is SameSite=Strict.
				.csrf(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/refresh", "/api/auth/logout")
						.permitAll()
						.requestMatchers(HttpMethod.GET, "/api/menu-images/*").permitAll()
						.requestMatchers("/api/auth/**").authenticated()
						// Users who must change their password have no role, so they are stopped here.
						.requestMatchers("/api/**").hasRole("CASHIER")
						.anyRequest().permitAll())
				.oauth2ResourceServer(server -> server
						.jwt(jwt -> jwt.jwtAuthenticationConverter(userJwtConverter))
						.authenticationEntryPoint(errorHandler)
						.accessDeniedHandler(errorHandler))
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint(errorHandler)
						.accessDeniedHandler(errorHandler))
				.build();
	}

	@Bean
	static RoleHierarchy roleHierarchy() {
		return RoleHierarchyImpl.fromHierarchy("""
				ROLE_ADMIN > ROLE_MANAGER
				ROLE_MANAGER > ROLE_CASHIER
				""");
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

}
