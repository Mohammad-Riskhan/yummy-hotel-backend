package com.riskhan.yummy_pos._bk.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.MenuItem;

import jakarta.persistence.LockModeType;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

	@Query("select i from MenuItem i join fetch i.category c order by c.sortOrder, c.name, i.name")
	List<MenuItem> findAllWithCategory();

	@Query("""
			select i from MenuItem i join fetch i.category c
			where i.active = true and c.active = true
			order by c.sortOrder, c.name, i.name
			""")
	List<MenuItem> findSellable();

	/** Locks the item, so it cannot be activated while its recipe is being emptied. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from MenuItem i where i.id = :id")
	Optional<MenuItem> findByIdForUpdate(Long id);

}
