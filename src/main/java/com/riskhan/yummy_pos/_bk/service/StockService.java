package com.riskhan.yummy_pos._bk.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.riskhan.yummy_pos._bk.dto.request.StockAdjustmentRequest;
import com.riskhan.yummy_pos._bk.dto.request.WastageRequest;
import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.dto.response.LowStockResponse;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.StockMovementResponse;
import com.riskhan.yummy_pos._bk.dto.response.StockShortageResponse;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLineIngredient;
import com.riskhan.yummy_pos._bk.entity.Purchase;
import com.riskhan.yummy_pos._bk.entity.User;

/** The only place that changes ingredient quantities. Every change writes a stock movement. */
public interface StockService {

	List<LowStockResponse> findLowOrOut();

	PageResponse<StockMovementResponse> findMovements(Long ingredientId, int page);

	IngredientResponse recordWastage(WastageRequest request, Long userId);

	IngredientResponse adjust(StockAdjustmentRequest request, Long userId);

	/** Adds a saved purchase to stock. The caller must have locked its ingredients in the same transaction. */
	void receive(Purchase purchase);

	/** Takes sold ingredients from stock. The caller must have locked them in the same transaction. */
	void sell(Order order, List<OrderLineIngredient> usages, User user);

	/**
	 * Undoes a sale. When the food was already made, the same amount is then recorded as wastage.
	 * The caller must have locked the ingredients in the same transaction.
	 */
	void reverseSale(Order order, List<OrderLineIngredient> usages, User user, boolean prepared, String reason);

	/** Ingredients with less in stock than needed. The map is ingredient ID to quantity. */
	List<StockShortageResponse> findShortages(Map<Long, BigDecimal> needed);

}
