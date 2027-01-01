package com.coachhub.coach.event;

final class InvalidAccountEvent extends RuntimeException {

    InvalidAccountEvent() {
        super("Invalid account status event");
    }
}
