package ru.learn.kafka.order.kafka.props;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "order.kafka")
public record KafkaProperties(
    int replicas,
    int partitions,
    int concurrency
) {
}
