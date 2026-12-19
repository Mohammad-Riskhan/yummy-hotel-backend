package com.riskhan.yummy_pos._bk.service;

import com.riskhan.yummy_pos._bk.dto.request.PayRequest;
import com.riskhan.yummy_pos._bk.dto.request.RefundRequest;
import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.security.AuthUser;

public interface PaymentService {

	/** Takes the full payment and sends any remaining new lines to the kitchen. */
	OrderResponse pay(Long orderId, PayRequest request, AuthUser user);

	/** Returns the full amount. Stock does not change, because the food was made. */
	OrderResponse refund(Long orderId, RefundRequest request, Long userId);

}
