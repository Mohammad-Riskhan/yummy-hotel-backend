package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.StockMovementResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.StockMovement;

@Component
public class StockMovementMapper {

	public StockMovementResponse toResponse(StockMovement movement) {
		Ingredient ingredient = movement.getIngredient();
		return new StockMovementResponse(movement.getId(), ingredient.getId(), ingredient.getName(),
				ingredient.getUnit(), movement.getType(), movement.getQuantityChange(),
				movement.getQuantityAfter(), movement.getUnitCost(), movement.getReferenceType(),
				movement.getReferenceId(), movement.getReason(), movement.getUser().getFullName(),
				movement.getCreatedAt());
	}

}
