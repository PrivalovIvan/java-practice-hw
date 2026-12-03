package ru.learn.kafka.notification.kafka.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.learn.kafka.common.events.OrderEvent;

@Slf4j
@Component
public class NotificationListener {

    @KafkaListener(
        groupId = "${spring.kafka.consumer.group-id}",
        topics = {"${notification.kafka.topics.sent-orders}"}
    )
    public void onNotification(OrderEvent event) {
        log.info("Уведомление о заказе {}. Заказ был успешно доставлен. ", event.orderId());
    }
}
