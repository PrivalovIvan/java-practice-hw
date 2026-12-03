package ru.learn.kafka.shipping.kafka.props;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shipping.kafka")
public record KafkaProperties(
    int replicas,
    int partitions,
    int concurrency
) {
}
