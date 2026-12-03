package ru.learn.kafka.order.kafka.config;

import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaErrorConfig {
    private final static String DLT_TEMPLATE = "%s.DLT";

    @Bean
    CommonErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> template) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
            template,
            (consumerRecord, e) -> new TopicPartition(
                DLT_TEMPLATE.formatted(consumerRecord.topic()),
                consumerRecord.partition()
            ));

        FixedBackOff backOff = new FixedBackOff(1000, 3);
        return new DefaultErrorHandler(recoverer, backOff);
    }
}
