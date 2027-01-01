package com.coachhub.coach.kyc.exception;

import org.springframework.http.HttpStatus;

public enum KycErrorCode {
    KYC_APPLICATION_ALREADY_EXISTS(HttpStatus.CONFLICT, "У тренера уже существует заявка на проверку"),
    KYC_APPLICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "Заявка на проверку не найдена"),
    KYC_APPLICATION_NOT_DRAFT(HttpStatus.CONFLICT, "Изменять можно только черновик заявки"),
    KYC_REQUIRED_DOCUMENTS_MISSING(HttpStatus.CONFLICT, "Для отправки заявки необходимы документ и фотография"),
    KYC_DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Документ не найден"),
    KYC_INVALID_PHOTO_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Фотография должна иметь формат JPEG или PNG"),
    KYC_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Некорректные параметры запроса"),
    KYC_FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "Превышен допустимый размер файла"),
    KYC_APPLICATION_NOT_PENDING(HttpStatus.CONFLICT, "Заявка уже назначена или не ожидает проверки"),
    KYC_APPLICATION_NOT_UNDER_REVIEW(HttpStatus.CONFLICT, "Заявка не находится на проверке"),
    KYC_REVIEWER_ACCESS_DENIED(HttpStatus.FORBIDDEN, "Вы не назначены проверяющим этой заявки"),
    KYC_SELF_REVIEW_FORBIDDEN(HttpStatus.FORBIDDEN, "Проверка собственной заявки запрещена"),
    KYC_INVALID_REJECTION_REASON(HttpStatus.BAD_REQUEST, "Укажите причину отказа длиной до 1000 символов"),
    KYC_INVALID_DECISION(HttpStatus.BAD_REQUEST, "Некорректное решение по заявке"),
    KYC_INVALID_QUEUE_STATUS(HttpStatus.BAD_REQUEST, "Допустимые статусы очереди PENDING и UNDER_REVIEW");

    private final HttpStatus status;
    private final String message;

    KycErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
