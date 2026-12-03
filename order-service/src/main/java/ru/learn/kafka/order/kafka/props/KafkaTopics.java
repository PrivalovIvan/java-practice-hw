package ru.learn.kafka.order.kafka.props;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "order.kafka.topics")
public record KafkaTopics(
    String newOrders,
    String payedOrders,
    String sentOrders,
    String newOrdersDlt,
    String payedOrdersDlt,
    String sentOrdersDlt
) {

}
