package com.riskhan.yummy_pos._bk.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.DiningTable;

import jakarta.persistence.LockModeType;

public interface DiningTableRepository extends JpaRepository<DiningTable, Long> {

	boolean existsByName(String name);

	boolean existsByNameAndIdNot(String name, Long id);

	@Query("select t from DiningTable t order by length(t.name), t.name")
	List<DiningTable> findAllInOrder();

	/** Locks the table, so two orders cannot take it at the same time. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from DiningTable t where t.id = :id")
	Optional<DiningTable> findByIdForUpdate(Long id);

}
