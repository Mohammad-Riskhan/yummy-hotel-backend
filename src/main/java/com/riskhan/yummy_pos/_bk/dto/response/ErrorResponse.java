package com.riskhan.yummy_pos._bk.dto.response;

import java.util.Map;

public record ErrorResponse(int status, String code, String message, Map<String, String> fieldErrors) {
}
