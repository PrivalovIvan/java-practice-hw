package ru.learn.kafka.payment.exception;

public class NotCorrectAmountException extends RuntimeException {
    public NotCorrectAmountException(String message) {
        super(message);
    }
}
