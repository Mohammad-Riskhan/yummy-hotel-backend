package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.MenuItemCostResponse;
import com.riskhan.yummy_pos._bk.dto.response.MenuItemResponse;
import com.riskhan.yummy_pos._bk.dto.response.RecipeLineResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.MenuItem;
import com.riskhan.yummy_pos._bk.entity.RecipeLine;
import com.riskhan.yummy_pos._bk.util.RecipeCost;

@Component
public class MenuItemMapper {

	public MenuItemResponse toResponse(MenuItem item) {
		return new MenuItemResponse(item.getId(), item.getCategory().getId(), item.getCategory().getName(),
				item.getName(), item.getPrice(), item.getImagePath(), item.isActive());
	}

	public MenuItemCostResponse toCostResponse(MenuItem item, RecipeCost cost) {
		return new MenuItemCostResponse(item.getId(), item.getCategory().getId(), item.getCategory().getName(),
				item.getName(), item.getPrice(), item.getImagePath(), item.isActive(), cost.ingredientCount(),
				cost.complete(), cost.total(), cost.profit(), cost.marginPercent());
	}

	public RecipeLineResponse toResponse(RecipeLine line) {
		Ingredient ingredient = line.getIngredient();
		return new RecipeLineResponse(ingredient.getId(), ingredient.getName(), ingredient.getUnit(),
				line.getQuantity(), ingredient.getAverageCost());
	}

}
