package ru.itmo.cs2.exception;

public class NotFoundException extends BusinessException {

    public NotFoundException(String message) {
        super(message);
    }
}
