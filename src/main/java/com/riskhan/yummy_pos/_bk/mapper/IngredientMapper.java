package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;

@Component
public class IngredientMapper {

	public IngredientResponse toResponse(Ingredient ingredient) {
		return new IngredientResponse(ingredient.getId(), ingredient.getName(), ingredient.getUnit(),
				ingredient.getQuantity(), ingredient.getReorderLevel(), ingredient.getAverageCost(),
				ingredient.isActive());
	}

}
