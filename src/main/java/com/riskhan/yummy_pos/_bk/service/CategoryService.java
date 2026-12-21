package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.CategoryRequest;
import com.riskhan.yummy_pos._bk.dto.response.CategoryResponse;

public interface CategoryService {

	List<CategoryResponse> findAll();

	CategoryResponse create(CategoryRequest request);

	CategoryResponse update(Long id, CategoryRequest request);

}
