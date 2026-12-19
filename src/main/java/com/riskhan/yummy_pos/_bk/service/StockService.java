package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.StockAdjustmentRequest;
import com.riskhan.yummy_pos._bk.dto.request.WastageRequest;
import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.dto.response.LowStockResponse;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.StockMovementResponse;
import com.riskhan.yummy_pos._bk.entity.Purchase;

/** The only place that changes ingredient quantities. Every change writes a stock movement. */
public interface StockService {

	List<LowStockResponse> findLowOrOut();

	PageResponse<StockMovementResponse> findMovements(Long ingredientId, int page);

	IngredientResponse recordWastage(WastageRequest request, Long userId);

	IngredientResponse adjust(StockAdjustmentRequest request, Long userId);

	/** Adds a saved purchase to stock. The caller must have locked its ingredients in the same transaction. */
	void receive(Purchase purchase);

}
