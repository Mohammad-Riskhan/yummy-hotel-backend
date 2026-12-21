package com.riskhan.yummy_pos._bk.service;

import java.util.List;

import com.riskhan.yummy_pos._bk.dto.request.DiningTableRequest;
import com.riskhan.yummy_pos._bk.dto.response.DiningTableResponse;

public interface DiningTableService {

	/** Every table, with its open order when it is occupied. */
	List<DiningTableResponse> findAll();

	DiningTableResponse create(DiningTableRequest request);

	DiningTableResponse update(Long id, DiningTableRequest request);

}
