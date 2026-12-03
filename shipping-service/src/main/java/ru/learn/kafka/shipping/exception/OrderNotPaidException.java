package ru.learn.kafka.shipping.exception;

public class OrderNotPaidException extends RuntimeException {
    public OrderNotPaidException(String s) {
        super(s);
    }
}
