package com.riskhan.yummy_pos._bk.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.Role;

import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Long> {

	boolean existsByUsername(String username);

	List<User> findAllByOrderByFullNameAsc();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from User u where u.username = :username")
	Optional<User> findByUsernameForUpdate(String username);

	/** Locks the rows, so two admins cannot deactivate each other at the same time. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from User u where u.role = :role and u.active = true order by u.id")
	List<User> findActiveByRoleForUpdate(Role role);

}
