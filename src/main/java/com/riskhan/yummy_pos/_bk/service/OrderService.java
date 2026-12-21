package com.riskhan.yummy_pos._bk.service;

import java.time.LocalDate;

import com.riskhan.yummy_pos._bk.dto.request.AddOrderLineRequest;
import com.riskhan.yummy_pos._bk.dto.request.CancelOrderRequest;
import com.riskhan.yummy_pos._bk.dto.request.CreateOrderRequest;
import com.riskhan.yummy_pos._bk.dto.request.DeliveryStatusRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateOrderLineRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateOrderRequest;
import com.riskhan.yummy_pos._bk.dto.request.VoidLineRequest;
import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.dto.response.OrderSummaryResponse;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.OrderType;
import com.riskhan.yummy_pos._bk.security.AuthUser;

public interface OrderService {

	/** Filters that are null are not used. The dates are the business day the order was made. */
	PageResponse<OrderSummaryResponse> search(OrderStatus status, OrderType type, LocalDate from, LocalDate to,
			String search, int page);

	OrderResponse findById(Long id);

	OrderResponse create(CreateOrderRequest request, Long userId);

	OrderResponse update(Long id, UpdateOrderRequest request);

	/** Adds to the same unsent item when the note and price are equal. */
	OrderResponse addLine(Long id, AddOrderLineRequest request);

	OrderResponse updateLine(Long id, Long lineId, UpdateOrderLineRequest request);

	OrderResponse removeLine(Long id, Long lineId);

	/** Sends the new lines to the kitchen and takes their ingredients from stock. */
	OrderResponse send(Long id, Long userId);

	OrderResponse voidLine(Long id, Long lineId, VoidLineRequest request, AuthUser user);

	OrderResponse updateDeliveryStatus(Long id, DeliveryStatusRequest request);

	OrderResponse cancel(Long id, CancelOrderRequest request, AuthUser user);

}
