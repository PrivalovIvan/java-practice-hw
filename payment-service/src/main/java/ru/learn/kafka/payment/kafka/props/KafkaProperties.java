package ru.learn.kafka.payment.kafka.props;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment.kafka")
public record KafkaProperties(
    int replicas,
    int partitions,
    int concurrency
) {
}
