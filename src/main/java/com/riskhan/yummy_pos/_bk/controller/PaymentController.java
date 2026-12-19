package com.riskhan.yummy_pos._bk.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.dto.request.DiscountRequest;
import com.riskhan.yummy_pos._bk.dto.request.PayRequest;
import com.riskhan.yummy_pos._bk.dto.request.RefundRequest;
import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.DiscountService;
import com.riskhan.yummy_pos._bk.service.PaymentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/** Discounts, payment and refund of one order. */
@RestController
@RequestMapping("/api/orders/{orderId}")
@PreAuthorize("hasRole('CASHIER')")
@RequiredArgsConstructor
public class PaymentController {

	private final PaymentService paymentService;
	private final DiscountService discountService;

	@PutMapping("/discount")
	public OrderResponse setBillDiscount(@PathVariable Long orderId, @Valid @RequestBody DiscountRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return discountService.set(orderId, null, request, user);
	}

	@DeleteMapping("/discount")
	public OrderResponse removeBillDiscount(@PathVariable Long orderId) {
		return discountService.remove(orderId, null);
	}

	@PutMapping("/lines/{lineId}/discount")
	public OrderResponse setLineDiscount(@PathVariable Long orderId, @PathVariable Long lineId,
			@Valid @RequestBody DiscountRequest request, @AuthenticationPrincipal AuthUser user) {
		return discountService.set(orderId, lineId, request, user);
	}

	@DeleteMapping("/lines/{lineId}/discount")
	public OrderResponse removeLineDiscount(@PathVariable Long orderId, @PathVariable Long lineId) {
		return discountService.remove(orderId, lineId);
	}

	@PostMapping("/pay")
	public OrderResponse pay(@PathVariable Long orderId, @Valid @RequestBody PayRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return paymentService.pay(orderId, request, user);
	}

	@PostMapping("/refund")
	@PreAuthorize("hasRole('MANAGER')")
	public OrderResponse refund(@PathVariable Long orderId, @Valid @RequestBody RefundRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return paymentService.refund(orderId, request, user.id());
	}

}
