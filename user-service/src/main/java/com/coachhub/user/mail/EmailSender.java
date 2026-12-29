package com.coachhub.user.mail;

public interface EmailSender {

    void sendVerificationCode(
            String email,
            String code
    );

    void sendPasswordResetCode(
            String email,
            String code
    );
}