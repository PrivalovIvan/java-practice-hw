package ru.learn.kafka.order.dto;

import java.math.BigDecimal;

public record OrderCreatedDto(
    BigDecimal amount,
    Long customerId
) {

}
