package com.riskhan.yummy_pos._bk.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	@Query("select t from RefreshToken t join fetch t.user where t.tokenHash = :tokenHash")
	Optional<RefreshToken> findByTokenHash(String tokenHash);

	@Modifying
	@Query("delete from RefreshToken t where t.tokenHash = :tokenHash")
	void deleteByTokenHash(String tokenHash);

	@Modifying
	@Query("delete from RefreshToken t where t.user.id = :userId")
	void deleteByUserId(Long userId);

	@Modifying
	@Query("delete from RefreshToken t where t.expiresAt < :now")
	void deleteExpired(Instant now);

}
