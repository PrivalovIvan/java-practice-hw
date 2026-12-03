package ru.learn.kafka.order.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import ru.learn.kafka.common.events.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
public class Order {
    private final UUID orderId;
    private final Long customerId;
    private final BigDecimal amount;
    private final LocalDateTime createdAt;
    private volatile OrderStatus status;

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Order order = (Order) o;
        return Objects.equals(orderId, order.orderId) &&
               Objects.equals(customerId, order.customerId) &&
               Objects.equals(amount, order.amount) &&
               Objects.equals(createdAt, order.createdAt) &&
               status == order.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId, customerId, amount, createdAt);
    }
}
