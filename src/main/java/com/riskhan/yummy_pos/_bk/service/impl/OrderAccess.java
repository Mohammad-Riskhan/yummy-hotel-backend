package com.riskhan.yummy_pos._bk.service.impl;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.enums.OrderStatus;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.ErrorCode;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.OrderMapper;
import com.riskhan.yummy_pos._bk.repository.OrderRepository;
import com.riskhan.yummy_pos._bk.service.KitchenService;
import com.riskhan.yummy_pos._bk.util.OrderCalculator;

import lombok.RequiredArgsConstructor;

/** Loads, locks and returns orders in the same way for every service that changes them. */
@Component
@RequiredArgsConstructor
class OrderAccess {

	private final OrderRepository orderRepository;
	private final KitchenService kitchenService;
	private final OrderMapper orderMapper;

	Order findForUpdate(Long id) {
		return orderRepository.findByIdForUpdate(id).orElseThrow(this::notFound);
	}

	Order findOpenForUpdate(Long id) {
		Order order = findForUpdate(id);
		if (order.getStatus() != OrderStatus.OPEN) {
			throw notOpen(order);
		}
		return order;
	}

	OrderLine findLine(Order order, Long lineId) {
		return order.getLines().stream().filter(line -> lineId.equals(line.getId())).findFirst()
				.orElseThrow(() -> new NotFoundException("This item is no longer in the order."));
	}

	OrderResponse recalculateAndRespond(Order order) {
		OrderCalculator.recalculate(order);
		return respond(order);
	}

	/** Flushing first gives new lines their ID and the order its new version. */
	OrderResponse respond(Order order) {
		orderRepository.flush();
		return orderMapper.toResponse(order, kitchenService.findShortages(order));
	}

	NotFoundException notFound() {
		return new NotFoundException("Order not found.");
	}

	ConflictException notOpen(Order order) {
		return new ConflictException(ErrorCode.ORDER_NOT_OPEN,
				"Order " + order.getOrderNo() + " is already " + order.getStatus().name().toLowerCase() + ".");
	}

}
