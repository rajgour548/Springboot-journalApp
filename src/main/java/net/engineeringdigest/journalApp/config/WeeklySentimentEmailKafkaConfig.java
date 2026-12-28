
package net.engineeringdigest.journalApp.config;

import net.engineeringdigest.journalApp.entities.WeeklySentimentEmailMessage;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;

@Configuration
public class WeeklySentimentEmailKafkaConfig {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<Object, Object>
    weeklySentimentEmailKafkaListenerContainerFactory(
            ConsumerFactory<Object, Object> consumerFactory,
            @Qualifier("weeklySentimentEmailErrorHandler")
            DefaultErrorHandler errorHandler) {

        ConcurrentKafkaListenerContainerFactory<Object, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(errorHandler);

        return factory;
    }

    @Bean
    public DefaultErrorHandler weeklySentimentEmailErrorHandler(
            KafkaTemplate<String, WeeklySentimentEmailMessage> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(kafkaTemplate);

        // Wait 1 second between retries; retry 3 times
        FixedBackOff backOff = new FixedBackOff(1000L, 3L);

        return new DefaultErrorHandler(recoverer, backOff);
    }

    @Bean
    public NewTopic weeklySentimentEmailDeadLetterTopic() {
        return TopicBuilder
                .name("weekly-sentiment-events.DLT")
                .partitions(1)
                .replicas(1)
                .build();
    }
}
