package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.response.StockShortageResponse;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;

/** Sends lines of an order to the kitchen, or takes them back, and keeps stock correct. */
public interface KitchenService {

	/** Takes the ingredients from stock and fixes the cost of each line. Does nothing without new lines. */
	void sendNewLines(Order order, Long userId);

	/** Ingredients go back to stock, or are recorded as wastage when the food was already made. */
	void voidLines(Order order, List<OrderLine> lines, String reason, boolean prepared, Long userId);

	/** Ingredients that the new lines need but stock does not have. */
	List<StockShortageResponse> findShortages(Order order);

}
