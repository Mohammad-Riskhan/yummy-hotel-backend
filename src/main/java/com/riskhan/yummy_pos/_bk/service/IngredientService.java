package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.IngredientRequest;
import com.riskhan.yummy_pos._bk.dto.response.IngredientResponse;

public interface IngredientService {

	List<IngredientResponse> findAll();

	IngredientResponse create(IngredientRequest request);

	IngredientResponse update(Long id, IngredientRequest request);

}
