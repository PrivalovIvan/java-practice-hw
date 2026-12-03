package ru.learn.kafka.shipping.kafka.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import ru.learn.kafka.common.events.OrderEvent;
import ru.learn.kafka.shipping.service.ShippingService;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class ShippingListener {

    private final ShippingService shippingService;

    @KafkaListener(
        topics = {"${shipping.kafka.topics.payed-orders}"},
        groupId = "${spring.kafka.consumer.group-id}"
    )
    public CompletableFuture<SendResult<String, OrderEvent>> onPaidOrder(OrderEvent event) {
        log.info("Получен заказ {} для отправки", event.orderId());
        return shippingService.shippingProcess(event);
    }
}
