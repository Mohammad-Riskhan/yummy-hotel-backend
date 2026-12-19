package com.riskhan.yummy_pos._bk.util;

public final class TextUtil {

	private TextUtil() {
	}

	/** For optional text: empty input is saved as null. */
	public static String trimToNull(String text) {
		return text == null || text.isBlank() ? null : text.trim();
	}

}
