package ru.learn.kafka.common.events;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderEvent(
    UUID orderId,
    Long customerId,
    BigDecimal amount,
    OrderStatus status,
    LocalDateTime createdAt
) {
}
