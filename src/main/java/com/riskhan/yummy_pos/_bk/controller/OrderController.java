package com.riskhan.yummy_pos._bk.controller;

import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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
import com.riskhan.yummy_pos._bk.service.OrderService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/orders")
@PreAuthorize("hasRole('CASHIER')")
@RequiredArgsConstructor
public class OrderController {

	private final OrderService orderService;

	@GetMapping
	public PageResponse<OrderSummaryResponse> search(@RequestParam(required = false) OrderStatus status,
			@RequestParam(required = false) OrderType type, @RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to, @RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page) {
		return orderService.search(status, type, from, to, search, page);
	}

	@GetMapping("/{id}")
	public OrderResponse findById(@PathVariable Long id) {
		return orderService.findById(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public OrderResponse create(@Valid @RequestBody CreateOrderRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return orderService.create(request, user.id());
	}

	@PutMapping("/{id}")
	public OrderResponse update(@PathVariable Long id, @Valid @RequestBody UpdateOrderRequest request) {
		return orderService.update(id, request);
	}

	@PostMapping("/{id}/lines")
	public OrderResponse addLine(@PathVariable Long id, @Valid @RequestBody AddOrderLineRequest request) {
		return orderService.addLine(id, request);
	}

	@PutMapping("/{id}/lines/{lineId}")
	public OrderResponse updateLine(@PathVariable Long id, @PathVariable Long lineId,
			@Valid @RequestBody UpdateOrderLineRequest request) {
		return orderService.updateLine(id, lineId, request);
	}

	@DeleteMapping("/{id}/lines/{lineId}")
	public OrderResponse removeLine(@PathVariable Long id, @PathVariable Long lineId) {
		return orderService.removeLine(id, lineId);
	}

	@PostMapping("/{id}/send")
	public OrderResponse send(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
		return orderService.send(id, user.id());
	}

	@PostMapping("/{id}/lines/{lineId}/void")
	public OrderResponse voidLine(@PathVariable Long id, @PathVariable Long lineId,
			@Valid @RequestBody VoidLineRequest request, @AuthenticationPrincipal AuthUser user) {
		return orderService.voidLine(id, lineId, request, user);
	}

	@PutMapping("/{id}/delivery-status")
	public OrderResponse updateDeliveryStatus(@PathVariable Long id,
			@Valid @RequestBody DeliveryStatusRequest request) {
		return orderService.updateDeliveryStatus(id, request);
	}

	@PostMapping("/{id}/cancel")
	public OrderResponse cancel(@PathVariable Long id, @Valid @RequestBody CancelOrderRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return orderService.cancel(id, request, user);
	}

}
