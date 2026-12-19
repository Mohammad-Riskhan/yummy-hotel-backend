package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.CreateMenuItemRequest;
import com.riskhan.yummy_pos._bk.dto.request.UpdateMenuItemRequest;
import com.riskhan.yummy_pos._bk.dto.response.MenuItemCostResponse;
import com.riskhan.yummy_pos._bk.dto.response.MenuItemResponse;

public interface MenuItemService {

	/** Active items in active categories, without cost. */
	List<MenuItemResponse> findSellable();

	/** Every item, with cost and profit. Managers and admins only. */
	List<MenuItemCostResponse> findAllWithCost();

	MenuItemCostResponse create(CreateMenuItemRequest request);

	MenuItemCostResponse update(Long id, UpdateMenuItemRequest request);

	MenuItemCostResponse setImage(Long id, byte[] image);

	MenuItemCostResponse removeImage(Long id);

}
