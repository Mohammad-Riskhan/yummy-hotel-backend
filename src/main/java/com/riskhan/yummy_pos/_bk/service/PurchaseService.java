package com.riskhan.yummy_pos._bk.service;

import com.riskhan.yummy_pos._bk.dto.request.CreatePurchaseRequest;
import com.riskhan.yummy_pos._bk.dto.response.PageResponse;
import com.riskhan.yummy_pos._bk.dto.response.PurchaseResponse;
import com.riskhan.yummy_pos._bk.dto.response.PurchaseSummaryResponse;

public interface PurchaseService {

	PageResponse<PurchaseSummaryResponse> findAll(int page);

	PurchaseResponse findById(Long id);

	PurchaseResponse create(CreatePurchaseRequest request, Long userId);

}
