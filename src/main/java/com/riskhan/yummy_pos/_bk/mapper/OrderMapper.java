package com.riskhan.yummy_pos._bk.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.OrderResponse;
import com.riskhan.yummy_pos._bk.dto.response.OrderSummaryResponse;
import com.riskhan.yummy_pos._bk.dto.response.StockShortageResponse;
import com.riskhan.yummy_pos._bk.entity.Order;
import com.riskhan.yummy_pos._bk.entity.OrderLine;
import com.riskhan.yummy_pos._bk.entity.User;

@Component
public class OrderMapper {

	public OrderSummaryResponse toSummary(Order order) {
		return new OrderSummaryResponse(order.getId(), order.getOrderNo(), order.getType(), order.getStatus(),
				tableName(order), order.getCustomerName(), order.getDeliveryStatus(), order.getTotal(),
				order.getCreatedBy().getFullName(), order.getCreatedAt());
	}

	public OrderResponse toResponse(Order order, List<StockShortageResponse> shortages) {
		return new OrderResponse(order.getId(), order.getOrderNo(), order.getType(), order.getStatus(),
				order.getTable() == null ? null : order.getTable().getId(), tableName(order),
				order.getCustomerName(), order.getCustomerPhone(), order.getCustomerAddress(),
				order.getDeliveryStatus(), order.getSubtotal(), order.getDeliveryCharge(), order.getTotal(),
				order.getCreatedBy().getFullName(), order.getCreatedAt(), order.getCancelReason(),
				fullName(order.getCancelledBy()), order.getCancelledAt(), order.getVersion(),
				order.getLines().stream().map(this::toResponse).toList(), shortages);
	}

	private OrderResponse.Line toResponse(OrderLine line) {
		return new OrderResponse.Line(line.getId(), line.getMenuItem().getId(), line.getItemName(),
				line.getUnitPrice(), line.getQuantity(), line.getLineNet(), line.getNote(), line.getStatus(),
				line.getSentAt(), line.getVoidReason(), line.getPrepared(), fullName(line.getVoidedBy()));
	}

	private String tableName(Order order) {
		return order.getTable() == null ? null : order.getTable().getName();
	}

	private String fullName(User user) {
		return user == null ? null : user.getFullName();
	}

}
