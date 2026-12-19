package com.riskhan.yummy_pos._bk.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.riskhan.yummy_pos._bk.entity.RecipeLine;

public interface RecipeLineRepository extends JpaRepository<RecipeLine, Long> {

	@Query("select l from RecipeLine l join fetch l.ingredient")
	List<RecipeLine> findAllWithIngredient();

	@Query("select l from RecipeLine l join fetch l.ingredient where l.menuItem.id = :menuItemId order by l.id")
	List<RecipeLine> findByMenuItemWithIngredient(Long menuItemId);

	/** Ingredients are not loaded here: before a sale they must be read with a lock. */
	@Query("select l from RecipeLine l where l.menuItem.id in :menuItemIds order by l.id")
	List<RecipeLine> findByMenuItems(Collection<Long> menuItemIds);

	boolean existsByIngredientId(Long ingredientId);

	@Query("""
			select i.name from RecipeLine l join l.menuItem i
			where l.ingredient.id = :ingredientId and i.active = true
			order by i.name
			""")
	List<String> findActiveItemNamesUsing(Long ingredientId);

}
