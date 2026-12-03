package ru.learn.kafka.payment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;
import ru.learn.kafka.common.events.OrderEvent;
import ru.learn.kafka.common.events.OrderStatus;
import ru.learn.kafka.payment.exception.NotCorrectAmountException;
import ru.learn.kafka.payment.kafka.props.KafkaTopics;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;
    private final KafkaTopics kafkaTopics;

    public CompletableFuture<SendResult<String, OrderEvent>> processPayment(OrderEvent event) {
        if (event.amount() == null || event.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new NotCorrectAmountException("Некорректная сумма заказа: " + event.amount());
        }

        OrderEvent paidEvent = new OrderEvent(
            event.orderId(),
            event.customerId(),
            event.amount(),
            OrderStatus.PAID,
            event.createdAt()
        );

        return kafkaTemplate.send(kafkaTopics.payedOrders(), paidEvent.orderId().toString(), paidEvent)
            .whenCompleteAsync((res, ex) -> {
                if (ex != null) {
                    log.error("Ошибка публикации оплаты заказа {}", event.orderId(), ex);
                } else {
                    var metadata = res.getRecordMetadata();
                    log.info("Заказ {} оплачен -> topic={}, partition={}, offset={}",
                        event.orderId(), metadata.topic(), metadata.partition(), metadata.offset());
                }
            });
    }
}
