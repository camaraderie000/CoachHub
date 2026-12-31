package com.coachhub.coach.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    COACH_ALREADY_EXISTS(
            HttpStatus.CONFLICT,
            "Карточка тренера уже существует"
    ),

    COACH_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "Карточка тренера не найдена"
    ),

    OFFERING_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "Услуга не найдена"
    ),

    INVALID_SPECIALIZATION(
            HttpStatus.BAD_REQUEST,
            "Указана недопустимая специализация"
    ),

    SPECIALIZATION_IN_USE(
            HttpStatus.CONFLICT,
            "Специализация используется в услугах тренера"
    ),

    INVALID_REQUEST(
            HttpStatus.BAD_REQUEST,
            "Некорректные данные запроса"
    ),

    ACCOUNT_INACTIVE(
            HttpStatus.FORBIDDEN,
            "Аккаунт пользователя неактивен"
    ),

    USER_SERVICE_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Сервис пользователей временно недоступен"
    ),

    DATABASE_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE,
            "База данных временно недоступна"
    ),

    DATA_CONFLICT(
            HttpStatus.CONFLICT,
            "Изменение конфликтует с существующими данными"
    ),

    UNAUTHORIZED(
            HttpStatus.UNAUTHORIZED,
            "Требуется авторизация"
    ),

    ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "Недостаточно прав доступа"
    ),

    FILE_EMPTY(
            HttpStatus.BAD_REQUEST,
            "Файл не должен быть пустым"
    ),

    FILE_TOO_LARGE(
            HttpStatus.PAYLOAD_TOO_LARGE,
            "Размер файла превышает допустимый лимит"
    ),

    FILE_TYPE_NOT_ALLOWED(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            "Допустимы только PDF, JPEG и PNG"
    ),

    INVALID_FILE_NAME(
            HttpStatus.BAD_REQUEST,
            "Недопустимое имя файла"
    ),

    INVALID_FILE_SIGNATURE(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            "Содержимое файла не соответствует его формату"
    ),

    FILE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "Файл не найден"
    ),

    FILE_STORAGE_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Объектное хранилище временно недоступно"
    );

    private final HttpStatus status;

    private final String message;

    ErrorCode(HttpStatus status, String message) {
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