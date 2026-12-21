package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.DiningTableResponse;
import com.riskhan.yummy_pos._bk.entity.DiningTable;
import com.riskhan.yummy_pos._bk.entity.Order;

@Component
public class DiningTableMapper {

	/** `openOrder` is null when the table is free. */
	public DiningTableResponse toResponse(DiningTable table, Order openOrder) {
		if (openOrder == null) {
			return new DiningTableResponse(table.getId(), table.getName(), table.getSeats(), table.isActive(),
					null, null, null, null);
		}
		return new DiningTableResponse(table.getId(), table.getName(), table.getSeats(), table.isActive(),
				openOrder.getId(), openOrder.getOrderNo(), openOrder.getTotal(), openOrder.getCreatedAt());
	}

}
