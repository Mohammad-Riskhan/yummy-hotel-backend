package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.dto.response.LowStockResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.enums.StockStatus;

@Component
public class IngredientMapper {

	public IngredientResponse toResponse(Ingredient ingredient) {
		return new IngredientResponse(ingredient.getId(), ingredient.getName(), ingredient.getUnit(),
				ingredient.getQuantity(), ingredient.getReorderLevel(), status(ingredient),
				ingredient.getAverageCost(), ingredient.isActive());
	}

	public LowStockResponse toLowStockResponse(Ingredient ingredient) {
		return new LowStockResponse(ingredient.getId(), ingredient.getName(), ingredient.getUnit(),
				ingredient.getQuantity(), ingredient.getReorderLevel(), status(ingredient));
	}

	private StockStatus status(Ingredient ingredient) {
		return StockStatus.of(ingredient.getQuantity(), ingredient.getReorderLevel());
	}

}
