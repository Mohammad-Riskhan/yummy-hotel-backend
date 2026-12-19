package com.riskhan.yummy_pos._bk.dto.response;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Slice;

public record PageResponse<T>(List<T> items, int page, boolean hasMore) {

	public static <E, T> PageResponse<T> of(Slice<E> slice, Function<E, T> mapper) {
		return new PageResponse<>(slice.getContent().stream().map(mapper).toList(), slice.getNumber(),
				slice.hasNext());
	}

}
