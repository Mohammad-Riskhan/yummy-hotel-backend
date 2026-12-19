package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.SupplierRequest;
import com.riskhan.yummy_pos._bk.dto.response.SupplierResponse;

public interface SupplierService {

	List<SupplierResponse> findAll();

	SupplierResponse create(SupplierRequest request);

	SupplierResponse update(Long id, SupplierRequest request);

}
