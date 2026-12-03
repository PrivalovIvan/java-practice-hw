package ru.learn.kafka.payment.kafka.config;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import ru.learn.kafka.payment.kafka.props.KafkaProperties;
import ru.learn.kafka.payment.kafka.props.KafkaTopics;

import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class KafkaConfig {

    private final KafkaProperties kafkaProps;
    private final KafkaTopics kafkaTopics;

    @Bean
    NewTopic payedOrdersTopic() {
        return buildTopic(kafkaTopics.payedOrders());
    }

    @Bean
    NewTopic payedOrdersDltTopic() {
        return buildDltTopic(kafkaTopics.payedOrdersDlt());
    }

    private NewTopic buildTopic(String name) {
        return TopicBuilder.name(name)
            .partitions(kafkaProps.partitions())
            .replicas(kafkaProps.replicas())
            .configs(Map.of("min.insync.replicas", "2"))
            .build();
    }

    private NewTopic buildDltTopic(String name) {
        return TopicBuilder.name(name)
            .partitions(kafkaProps.partitions())
            .replicas(kafkaProps.replicas())
            .configs(Map.of(
                "retention.ms", "-1",
                "min.insync.replicas", "2"
            ))
            .build();
    }
}
