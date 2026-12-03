package ru.learn.kafka.shipping.kafka.props;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shipping.kafka.topics")
public record KafkaTopics(
    String payedOrders,
    String sentOrders,
    String sentOrdersDlt
) {

}
