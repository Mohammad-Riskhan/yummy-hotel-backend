package com.riskhan.yummy_pos._bk.exception;

/** The action needs a manager or admin. */
public class ApprovalRequiredException extends ApiException {

	public ApprovalRequiredException(String message) {
		super(ErrorCode.APPROVAL_REQUIRED, message);
	}

}
