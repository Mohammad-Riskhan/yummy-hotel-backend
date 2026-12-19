package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.PayRequest;
import com.riskhan.yummy_pos._bk.dto.request.RefundRequest;
import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.Payment;
import com.riskhan.yummy_pos._bk.entity.User;
import com.riskhan.yummy_pos._bk.enums.LineStatus;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.enums.PaymentMethod;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.repository.UserRepository;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.DiscountService;
import com.riskhan.yummy_pos._bk.service.KitchenService;
import com.riskhan.yummy_pos._bk.service.PaymentService;
import com.riskhan.yummy_pos._bk.util.TextUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

	private final OrderAccess orderAccess;
	private final DiscountService discountService;
	private final KitchenService kitchenService;
	private final UserRepository userRepository;

	@Override
	@Transactional
	public OrderResponse pay(Long orderId, PayRequest request, AuthUser user) {
		// A second click waits here for the lock, and then finds the order already paid (PAY-7).
		Order order = orderAccess.findOpenForUpdate(orderId);
		if (order.getLines(LineStatus.NEW).isEmpty() && order.getLines(LineStatus.SENT).isEmpty()) {
			throw new ConflictException(ErrorCode.CONFLICT, "Add an item before payment.");
		}
		checkParts(request.payments(), order.getTotal());
		discountService.checkBeforePayment(order, user, request.approver());
		kitchenService.sendNewLines(order, user.id());

		Instant now = Instant.now();
		User paidBy = userRepository.getReferenceById(user.id());
		for (PayRequest.Part part : request.payments()) {
			order.getPayments().add(newPayment(order, part, paidBy, now));
		}
		order.setStatus(OrderStatus.PAID);
		order.setPaidBy(paidBy);
		order.setPaidAt(now);
		return orderAccess.respond(order);
	}

	@Override
	@Transactional
	public OrderResponse refund(Long orderId, RefundRequest request, Long userId) {
		Order order = orderAccess.findForUpdate(orderId);
		if (order.getStatus() != OrderStatus.PAID) {
			throw new ConflictException(ErrorCode.CONFLICT, "Only a paid order can be refunded.");
		}
		order.setStatus(OrderStatus.REFUNDED);
		order.setRefundReason(request.reason().trim());
		order.setRefundMethod(request.method());
		order.setRefundedBy(userRepository.getReferenceById(userId));
		order.setRefundedAt(Instant.now());
		return orderAccess.respond(order);
	}

	private void checkParts(List<PayRequest.Part> parts, BigDecimal total) {
		BigDecimal sum = BigDecimal.ZERO;
		boolean hasCash = false;
		for (int i = 0; i < parts.size(); i++) {
			PayRequest.Part part = parts.get(i);
			String path = "payments[" + i + "].";
			if (part.method() == PaymentMethod.CASH) {
				if (hasCash) {
					throw new InvalidInputException(path + "method", "Enter all cash in one payment.");
				}
				hasCash = true;
				if (part.cashReceived() == null || part.cashReceived().compareTo(part.amount()) < 0) {
					throw new InvalidInputException(path + "cashReceived", "The cash received is not enough.");
				}
			}
			else if (TextUtil.trimToNull(part.referenceNo()) == null) {
				throw new InvalidInputException(path + "referenceNo", "Enter the reference number.");
			}
			sum = sum.add(part.amount());
		}
		// Also stops a payment from a screen that shows an older total.
		if (sum.compareTo(total) != 0) {
			throw new ConflictException(ErrorCode.PAYMENT_MISMATCH, "The bill is Rs. %,.2f, but the payments add up to Rs. %,.2f."
					.formatted(total, sum));
		}
	}

	private Payment newPayment(Order order, PayRequest.Part part, User paidBy, Instant now) {
		Payment payment = new Payment();
		payment.setOrder(order);
		payment.setMethod(part.method());
		payment.setAmount(part.amount());
		if (part.method() == PaymentMethod.CASH) {
			payment.setCashReceived(part.cashReceived());
			payment.setChangeGiven(part.cashReceived().subtract(part.amount()));
		}
		else {
			payment.setReferenceNo(part.referenceNo().trim());
		}
		payment.setCreatedBy(paidBy);
		payment.setCreatedAt(now);
		return payment;
	}

}
