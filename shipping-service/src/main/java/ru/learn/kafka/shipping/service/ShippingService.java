package ru.learn.kafka.shipping.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;
import ru.learn.kafka.common.events.OrderEvent;
import ru.learn.kafka.common.events.OrderStatus;
import ru.learn.kafka.shipping.exception.OrderNotPaidException;
import ru.learn.kafka.shipping.kafka.props.KafkaTopics;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShippingService {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;
    private final KafkaTopics kafkaTopics;

    public CompletableFuture<SendResult<String, OrderEvent>> shippingProcess(OrderEvent event) {
        if (event.status() != OrderStatus.PAID) {
            log.error("Заказ {} не оплачен!", event.orderId());
            return CompletableFuture.failedFuture(new OrderNotPaidException("Заказ не оплачен!"));
        }
        OrderEvent sentEvent = new OrderEvent(
            event.orderId(),
            event.customerId(),
            event.amount(),
            OrderStatus.SHIPPED,
            event.createdAt()
        );

        return kafkaTemplate.send(kafkaTopics.sentOrders(), sentEvent.orderId().toString(), sentEvent)
            .whenComplete((res, ex) -> {
                if (ex != null) {
                    log.error("Ошибка при отправке события для отправки заказа {}", sentEvent.orderId(), ex);
                } else {
                    var metadata = res.getRecordMetadata();
                    log.info("Заказ {} отправлен -> topic={}, partition={}, offset={}",
                        event.orderId(), metadata.topic(), metadata.partition(), metadata.offset());
                }
            });
    }
}
