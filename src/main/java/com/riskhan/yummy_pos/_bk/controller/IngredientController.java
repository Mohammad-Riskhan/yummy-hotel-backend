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

import com.riskhan.yummy_pos._bk.dto.request.IngredientRequest;
import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;
import com.riskhan.yummy_pos._bk.service.IngredientService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/ingredients")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class IngredientController {

	private final IngredientService ingredientService;

	@GetMapping
	public List<IngredientResponse> findAll() {
		return ingredientService.findAll();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public IngredientResponse create(@Valid @RequestBody IngredientRequest request) {
		return ingredientService.create(request);
	}

	@PutMapping("/{id}")
	public IngredientResponse update(@PathVariable Long id, @Valid @RequestBody IngredientRequest request) {
		return ingredientService.update(id, request);
	}

}
