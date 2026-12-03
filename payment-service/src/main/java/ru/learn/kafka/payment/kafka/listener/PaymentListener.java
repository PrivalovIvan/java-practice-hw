package ru.learn.kafka.payment.kafka.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import ru.learn.kafka.common.events.OrderEvent;
import ru.learn.kafka.payment.service.PaymentService;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentListener {

    private final PaymentService paymentService;

    @KafkaListener(
        topics = {"${payment.kafka.topics.new-orders}"},
        groupId = "${spring.kafka.consumer.group-id}"
    )
    public CompletableFuture<SendResult<String, OrderEvent>> onNewOrder(OrderEvent event) {
        log.info("Получен новый заказ {} на сумму {}", event.orderId(), event.amount());
        return paymentService.processPayment(event);
    }
}
