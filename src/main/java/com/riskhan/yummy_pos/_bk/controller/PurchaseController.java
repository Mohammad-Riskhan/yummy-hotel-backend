package com.riskhan.yummy_pos._bk.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.dto.request.CreatePurchaseRequest;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.PurchaseResponse;
import com.riskhan.yummy_pos._bk.dto.response.PurchaseSummaryResponse;
import com.riskhan.yummy_pos._bk.security.AuthUser;
import com.riskhan.yummy_pos._bk.service.PurchaseService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/purchases")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class PurchaseController {

	private final PurchaseService purchaseService;

	@GetMapping
	public PageResponse<PurchaseSummaryResponse> findAll(@RequestParam(defaultValue = "0") int page) {
		return purchaseService.findAll(page);
	}

	@GetMapping("/{id}")
	public PurchaseResponse findById(@PathVariable Long id) {
		return purchaseService.findById(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PurchaseResponse create(@Valid @RequestBody CreatePurchaseRequest request,
			@AuthenticationPrincipal AuthUser user) {
		return purchaseService.create(request, user.id());
	}

}
