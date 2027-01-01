package com.coachhub.user.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    EMAIL_ALREADY_EXISTS(
            HttpStatus.CONFLICT,
            "Пользователь с таким email уже существует"
    ),

    INVALID_VERIFICATION_CODE(
            HttpStatus.BAD_REQUEST,
            "Неверный или просроченный код подтверждения"
    ),

    VERIFICATION_ATTEMPTS_EXCEEDED(
            HttpStatus.TOO_MANY_REQUESTS,
            "Превышено количество попыток ввода кода"
    ),

    VERIFICATION_CODE_RATE_LIMIT(
            HttpStatus.TOO_MANY_REQUESTS,
            "Повторная отправка кода временно недоступна"
    ),

    EMAIL_VERIFICATION_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Сервис подтверждения почты временно недоступен"
    ),

    EMAIL_ALREADY_VERIFIED(
            HttpStatus.CONFLICT,
            "Email уже подтверждён"
    ),

    ACCOUNT_MODERATION_FORBIDDEN(
            HttpStatus.FORBIDDEN,
            "Нельзя менять статус собственного аккаунта или администратора"
    ),

    ACCOUNT_STATUS_CONFLICT(
            HttpStatus.CONFLICT,
            "Текущий статус аккаунта не допускает эту операцию"
    ),

    ACCOUNT_BLOCKED(
            HttpStatus.FORBIDDEN,
            "Аккаунт заблокирован"
    ),

    INVALID_CREDENTIALS(
            HttpStatus.UNAUTHORIZED,
            "Неверный email или пароль"
    ),

    EMAIL_NOT_VERIFIED(
            HttpStatus.FORBIDDEN,
            "Необходимо подтвердить электронную почту"
    ),

    INVALID_REFRESH_TOKEN(
            HttpStatus.UNAUTHORIZED,
            "Недействительный или просроченный refresh token"
    ),

    UNAUTHORIZED(
            HttpStatus.UNAUTHORIZED,
            "Требуется авторизация"
    ),

    ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "Недостаточно прав доступа"
    ),

    USER_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "Пользователь не найден"
    ),

    ROLE_ALREADY_ASSIGNED(
            HttpStatus.CONFLICT,
            "Пользователь уже имеет указанную роль"
    ),

    ROLE_ASSIGNMENT_FORBIDDEN(
            HttpStatus.FORBIDDEN,
            "Самостоятельное назначение этой роли запрещено"
    ),

    ATHLETE_ROLE_REQUIRED(
            HttpStatus.FORBIDDEN,
            "Для изменения профиля атлета необходима роль ATHLETE"
    ),

    INVALID_PASSWORD_RESET_CODE(
            HttpStatus.BAD_REQUEST,
            "Неверный или просроченный код восстановления пароля"
    ),

    PASSWORD_RESET_ATTEMPTS_EXCEEDED(
            HttpStatus.TOO_MANY_REQUESTS,
            "Превышено количество попыток ввода кода восстановления"
    ),

    LOGIN_RATE_LIMIT_EXCEEDED(
            HttpStatus.TOO_MANY_REQUESTS,
            "Слишком много попыток входа. Попробуйте позже"
    ),

    AUTH_STORAGE_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Сервис авторизации временно недоступен"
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
