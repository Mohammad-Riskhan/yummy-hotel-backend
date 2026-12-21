package com.riskhan.yummy_pos._bk.service;

import java.math.BigDecimal;

import com.riskhan.yummy_pos._bk.dto.request.ApproverRequest;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.enums.ApprovalType;
import com.riskhan.yummy_pos._bk.security.AuthUser;

public interface ApprovalService {

	/**
	 * Makes sure that a manager or admin allows an action, and records who did. Managers and admins allow
	 * their own actions. For a cashier, the approver's login is checked.
	 *
	 * @param line null when the action is for the whole order
	 * @param percent the total discount, or null for other actions
	 * @param reason shown to a cashier who still needs an approver
	 */
	void require(ApprovalType type, Order order, OrderLine line, BigDecimal percent, AuthUser user,
			ApproverRequest approver, String reason);

}
