package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.RecipeRequest;
import com.riskhan.yummy_pos._bk.dto.response.RecipeLineResponse;

public interface RecipeService {

	List<RecipeLineResponse> find(Long menuItemId);

	List<RecipeLineResponse> replace(Long menuItemId, RecipeRequest request);

}
