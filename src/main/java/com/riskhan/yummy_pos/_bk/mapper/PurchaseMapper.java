package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.PurchaseResponse;
import com.riskhan.yummy_pos._bk.dto.response.PurchaseSummaryResponse;
import com.riskhan.yummy_pos._bk.entity.Ingredient;
import com.riskhan.yummy_pos._bk.entity.Purchase;
import com.riskhan.yummy_pos._bk.entity.PurchaseLine;

@Component
public class PurchaseMapper {

	public PurchaseSummaryResponse toSummary(Purchase purchase) {
		return new PurchaseSummaryResponse(purchase.getId(), purchase.getSupplier().getName(),
				purchase.getInvoiceNo(), purchase.getPurchaseDate(), purchase.getTotalCost(),
				purchase.getCreatedBy().getFullName(), purchase.getCreatedAt());
	}

	public PurchaseResponse toResponse(Purchase purchase) {
		return new PurchaseResponse(purchase.getId(), purchase.getSupplier().getName(), purchase.getInvoiceNo(),
				purchase.getPurchaseDate(), purchase.getTotalCost(), purchase.getCreatedBy().getFullName(),
				purchase.getCreatedAt(), purchase.getLines().stream().map(this::toResponse).toList());
	}

	private PurchaseResponse.Line toResponse(PurchaseLine line) {
		Ingredient ingredient = line.getIngredient();
		return new PurchaseResponse.Line(ingredient.getId(), ingredient.getName(), ingredient.getUnit(),
				line.getQuantity(), line.getTotalCost());
	}

}
