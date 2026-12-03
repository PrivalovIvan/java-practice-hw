package ru.learn.kafka.shipping.kafka.config;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import ru.learn.kafka.shipping.kafka.props.KafkaProperties;
import ru.learn.kafka.shipping.kafka.props.KafkaTopics;

import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class KafkaConfig {

    private final KafkaProperties kafkaProps;
    private final KafkaTopics kafkaTopics;

    @Bean
    NewTopic sentOrdersTopic() {
        return buildTopic(kafkaTopics.sentOrders());
    }

    @Bean
    NewTopic sentOrdersDltTopic() {
        return buildDltTopic(kafkaTopics.sentOrdersDlt());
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
