package com.riskhan.yummy_pos._bk.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.CategoryRequest;
import com.riskhan.yummy_pos._bk.dto.response.CategoryResponse;
import com.riskhan.yummy_pos._bk.entity.Category;
import com.riskhan.yummy_pos._bk.exception.ConflictException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.mapper.CategoryMapper;
import com.riskhan.yummy_pos._bk.repository.CategoryRepository;
import com.riskhan.yummy_pos._bk.service.CategoryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

	private static final String NAME_USED = "This category already exists.";

	private final CategoryRepository categoryRepository;
	private final CategoryMapper categoryMapper;

	@Override
	@Transactional(readOnly = true)
	public List<CategoryResponse> findAll() {
		return categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream().map(categoryMapper::toResponse)
				.toList();
	}

	@Override
	@Transactional
	public CategoryResponse create(CategoryRequest request) {
		if (categoryRepository.existsByName(request.name().trim())) {
			throw new ConflictException("name", NAME_USED);
		}
		Category category = new Category();
		apply(request, category);
		return categoryMapper.toResponse(categoryRepository.save(category));
	}

	@Override
	@Transactional
	public CategoryResponse update(Long id, CategoryRequest request) {
		Category category = categoryRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Category not found."));
		if (categoryRepository.existsByNameAndIdNot(request.name().trim(), id)) {
			throw new ConflictException("name", NAME_USED);
		}
		apply(request, category);
		return categoryMapper.toResponse(category);
	}

	private void apply(CategoryRequest request, Category category) {
		category.setName(request.name().trim());
		category.setSortOrder(request.sortOrder());
		category.setActive(request.active());
	}

}
