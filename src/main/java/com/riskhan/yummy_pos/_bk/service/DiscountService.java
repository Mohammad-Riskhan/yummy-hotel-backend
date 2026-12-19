package com.riskhan.yummy_pos._bk.service;

import com.riskhan.yummy_pos._bk.dto.request.ApproverRequest;
import com.riskhan.yummy_pos._bk.dto.request.DiscountRequest;
import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.security.AuthUser;

public interface DiscountService {

	/** Sets or replaces the discount on one line, or on the whole bill when lineId is null. */
	OrderResponse set(Long orderId, Long lineId, DiscountRequest request, AuthUser user);

	OrderResponse remove(Long orderId, Long lineId);

	/** Checks the limit again before payment, because the order may have changed (DISC-8). */
	void checkBeforePayment(Order order, AuthUser user, ApproverRequest approver);

}
