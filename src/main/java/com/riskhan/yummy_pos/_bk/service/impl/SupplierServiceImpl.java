package com.riskhan.yummy_pos._bk.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.SupplierRequest;
import com.riskhan.yummy_pos._bk.dto.response.SupplierResponse;
import com.riskhan.yummy_pos._bk.entity.Supplier;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.SupplierMapper;
import com.riskhan.yummy_pos._bk.repository.SupplierRepository;
import com.riskhan.yummy_pos._bk.service.SupplierService;
import com.riskhan.yummy_pos._bk.util.TextUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {

	private static final String NAME_USED = "This supplier already exists.";

	private final SupplierRepository supplierRepository;
	private final SupplierMapper supplierMapper;

	@Override
	@Transactional(readOnly = true)
	public List<SupplierResponse> findAll() {
		return supplierRepository.findAllByOrderByNameAsc().stream().map(supplierMapper::toResponse).toList();
	}

	@Override
	@Transactional
	public SupplierResponse create(SupplierRequest request) {
		if (supplierRepository.existsByName(request.name().trim())) {
			throw new ConflictException("name", NAME_USED);
		}
		Supplier supplier = new Supplier();
		apply(request, supplier);
		return supplierMapper.toResponse(supplierRepository.save(supplier));
	}

	@Override
	@Transactional
	public SupplierResponse update(Long id, SupplierRequest request) {
		Supplier supplier = supplierRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Supplier not found."));
		if (supplierRepository.existsByNameAndIdNot(request.name().trim(), id)) {
			throw new ConflictException("name", NAME_USED);
		}
		apply(request, supplier);
		return supplierMapper.toResponse(supplier);
	}

	private void apply(SupplierRequest request, Supplier supplier) {
		supplier.setName(request.name().trim());
		supplier.setPhone(TextUtil.trimToNull(request.phone()));
		supplier.setActive(request.active());
	}

}
