package ru.learn.kafka.payment.kafka.props;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment.kafka.topics")
public record KafkaTopics(
    String newOrders,
    String payedOrders,
    String payedOrdersDlt
) {

}
