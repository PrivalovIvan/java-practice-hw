package ru.learn.kafka.payment.kafka.config;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import ru.learn.kafka.payment.exception.NotCorrectAmountException;

@Configuration
@RequiredArgsConstructor
public class KafkaErrorConfig {
    private final static String DLT_TEMPLATE = "%s.DLT";

    @Bean
    CommonErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> template) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
            template,
            ((consumerRecord, e) -> new TopicPartition(
                DLT_TEMPLATE.formatted(consumerRecord.topic()),
                consumerRecord.partition()
            ))
        );

        FixedBackOff backOff = new FixedBackOff(1000, 3);
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(NotCorrectAmountException.class);
        return handler;
    }
}
