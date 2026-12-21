package com.riskhan.yummy_pos._bk.exception;

/** The approver's login is wrong or not allowed. Not a 401, because the cashier is still logged in. */
public class ApprovalInvalidException extends ApiException {

	public ApprovalInvalidException(String message) {
		super(ErrorCode.APPROVAL_INVALID, message);
	}

}
