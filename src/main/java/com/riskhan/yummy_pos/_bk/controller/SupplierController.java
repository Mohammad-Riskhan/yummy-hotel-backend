package com.riskhan.yummy_pos._bk.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.dto.request.SupplierRequest;
import com.riskhan.yummy_pos._bk.dto.response.SupplierResponse;
import com.riskhan.yummy_pos._bk.service.SupplierService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/suppliers")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class SupplierController {

	private final SupplierService supplierService;

	@GetMapping
	public List<SupplierResponse> findAll() {
		return supplierService.findAll();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public SupplierResponse create(@Valid @RequestBody SupplierRequest request) {
		return supplierService.create(request);
	}

	@PutMapping("/{id}")
	public SupplierResponse update(@PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
		return supplierService.update(id, request);
	}

}
