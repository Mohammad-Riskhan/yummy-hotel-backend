package com.riskhan.yummy_pos._bk.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.StockMovement;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

	@Query("""
			select m from StockMovement m join fetch m.ingredient i join fetch m.user
			where :ingredientId is null or i.id = :ingredientId
			order by m.id desc
			""")
	Slice<StockMovement> findNewestFirst(Long ingredientId, Pageable pageable);

}
