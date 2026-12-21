package com.riskhan.yummy_pos._bk.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.Ingredient;

import jakarta.persistence.LockModeType;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

	boolean existsByName(String name);

	boolean existsByNameAndIdNot(String name, Long id);

	List<Ingredient> findAllByOrderByNameAsc();

	@Query("""
			select i from Ingredient i
			where i.active = true and (i.quantity <= 0 or i.quantity <= i.reorderLevel)
			order by case when i.quantity <= 0 then 0 else 1 end, i.name
			""")
	List<Ingredient> findLowOrOut();

	/** Lock before reading: every change to an ingredient goes through a locked row, so no stock change is lost. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from Ingredient i where i.id = :id")
	Optional<Ingredient> findByIdForUpdate(Long id);

	/** Locks in ID order, so two changes at the same time cannot block each other. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from Ingredient i where i.id in :ids order by i.id")
	List<Ingredient> findAllByIdForUpdate(Collection<Long> ids);

}
