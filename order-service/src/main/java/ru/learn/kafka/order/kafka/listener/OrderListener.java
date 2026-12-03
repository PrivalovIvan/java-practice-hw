package ru.learn.kafka.order.kafka.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.learn.kafka.common.events.OrderEvent;
import ru.learn.kafka.order.service.OrderService;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderListener {
    private final OrderService orderService;

    @KafkaListener(
        topics = {"${order.kafka.topics.payed-orders}", "${order.kafka.topics.sent-orders}"},
        groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onOrderStatusChanged(OrderEvent event) {
        log.info("Получено обновление статуса заказа {}: {}", event.orderId(), event.status());
        orderService.updateStatus(event.orderId(), event.status());
    }
}
