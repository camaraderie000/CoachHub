package com.coachhub.coach.kyc.exception;

public class KycException extends RuntimeException {

    private final KycErrorCode errorCode;

    public KycException(KycErrorCode errorCode) {
        super(errorCode.getMessage());

        this.errorCode = errorCode;
    }

    public KycErrorCode getErrorCode() {
        return errorCode;
    }
}