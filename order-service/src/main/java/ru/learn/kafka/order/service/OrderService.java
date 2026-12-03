package ru.learn.kafka.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import ru.learn.kafka.common.events.OrderEvent;
import ru.learn.kafka.common.events.OrderStatus;
import ru.learn.kafka.order.dto.OrderCreatedDto;
import ru.learn.kafka.order.entity.Order;
import ru.learn.kafka.order.exception.OrderNotFoundException;
import ru.learn.kafka.order.exception.OrderPublishException;
import ru.learn.kafka.order.kafka.props.KafkaTopics;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final Duration PUBLISH_TIMEOUT = Duration.ofSeconds(5);
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
        OrderStatus.CREATED, EnumSet.of(OrderStatus.PAID, OrderStatus.CANCELLED),
        OrderStatus.PAID, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
        OrderStatus.SHIPPED, EnumSet.of(OrderStatus.COMPLETED),
        OrderStatus.COMPLETED, EnumSet.noneOf(OrderStatus.class),
        OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class)
    );

    private final KafkaTopics topics;
    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    // in-memory storage
    private final ConcurrentHashMap<UUID, Order> orders = new ConcurrentHashMap<>();

    public Order createOrder(OrderCreatedDto orderDto) {
        // по хорошему бы, orderId получать от клиента, чтобы не было дубликата при падении продюсера
        UUID orderId = UUID.randomUUID();
        var createdAt = LocalDateTime.now();

        Order order = new Order(orderId, orderDto.customerId(), orderDto.amount(), createdAt, OrderStatus.CREATED);
        OrderEvent orderEvent = new OrderEvent(orderId, orderDto.customerId(), orderDto.amount(), OrderStatus.CREATED, createdAt);

        try {

            kafkaTemplate.send(topics.newOrders(), orderId.toString(), orderEvent)
                .get(PUBLISH_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OrderPublishException("Публикация заказа " + orderId + " прервана", e);
        } catch (ExecutionException e) {
            throw new OrderPublishException("Не удалось опубликовать заказ " + orderId, e.getCause());
        } catch (TimeoutException e) {
            throw new OrderPublishException(
                "Брокер не подтвердил заказ " + orderId + " за " + PUBLISH_TIMEOUT.toSeconds() + " с", e);
        }

        orders.put(orderId, order);
        log.info("Заказ {} создан и опубликован в {}", orderId, topics.newOrders());
        return order;
    }

    public Order getOrder(UUID id) {
        Order order = orders.get(id);
        if (Objects.isNull(order)) {
            throw new OrderNotFoundException("Заказ " + id + " не найден");
        }

        return order;
    }

    public void updateStatus(UUID id, OrderStatus newStatus) {
        Order updated = orders.computeIfPresent(id, (k, order) -> {
            OrderStatus currentStatus = order.getStatus();
            if (!ALLOWED_TRANSITIONS.getOrDefault(currentStatus, EnumSet.noneOf(OrderStatus.class)).contains(newStatus)) {
                log.warn("Отклонён недопустимый переход {} -> {} для заказа {}", currentStatus, newStatus, id);
                return order;
            }
            order.setStatus(newStatus);
            log.info("Статус заказа {} изменен на {}", id, newStatus);
            return order;
        });

        if (updated == null) {
            log.warn("Заказ {} не найден при попытке обновить статус на {}", id, newStatus);
        }
    }
}
