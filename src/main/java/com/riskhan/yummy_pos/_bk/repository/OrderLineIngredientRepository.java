package com.riskhan.yummy_pos._bk.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.entity.OrderLineIngredient;

public interface OrderLineIngredientRepository extends JpaRepository<OrderLineIngredient, Long> {

	/** Ingredients are not loaded here: they must be read with a lock before stock changes. */
	@Query("select u from OrderLineIngredient u where u.orderLine in :lines order by u.id")
	List<OrderLineIngredient> findByLines(Collection<OrderLine> lines);

}
