package com.riskhan.yummy_pos._bk.mapper;

import org.springframework.stereotype.Component;

import com.riskhan.yummy_pos._bk.dto.response.SupplierResponse;
import com.riskhan.yummy_pos._bk.entity.Supplier;

@Component
public class SupplierMapper {

	public SupplierResponse toResponse(Supplier supplier) {
		return new SupplierResponse(supplier.getId(), supplier.getName(), supplier.getPhone(),
				supplier.isActive());
	}

}
