package net.engineeringdigest.journalApp.config;

import net.engineeringdigest.journalApp.dto.JournalMoodAnalysisMessage;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.Deserializer;

import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.beans.factory.annotation.Qualifier;

import java.util.Map;

@Configuration
public class JournalMoodAnalysisConsumerConfig {


    private ConsumerFactory<String, JournalMoodAnalysisMessage>
    journalMoodAnalysisConsumerFactory(KafkaProperties kafkaProperties) {

        Map<String, Object> properties =
                kafkaProperties.buildConsumerProperties();

        properties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                "journal-mood-analysis-group"
        );

        properties.put(
                JsonDeserializer.VALUE_DEFAULT_TYPE,
                JournalMoodAnalysisMessage.class.getName()
        );

        properties.put(
                JsonDeserializer.TRUSTED_PACKAGES,
                "net.engineeringdigest.journalApp.dto"
        );

        properties.put(
                JsonDeserializer.USE_TYPE_INFO_HEADERS,
                false
        );

        return new DefaultKafkaConsumerFactory<>(
                properties,
                new StringDeserializer(),
                new JsonDeserializer<>()
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String, JournalMoodAnalysisMessage>
    journalMoodAnalysisKafkaListenerContainerFactory(
            KafkaProperties kafkaProperties,
            @Qualifier("journalMoodAnalysisErrorHandler")
            DefaultErrorHandler journalMoodAnalysisErrorHandler) {

        ConcurrentKafkaListenerContainerFactory<
                String, JournalMoodAnalysisMessage> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(
                journalMoodAnalysisConsumerFactory(kafkaProperties)
        );

        factory.setCommonErrorHandler(journalMoodAnalysisErrorHandler);

        return factory;
    }
    @Bean
    public DefaultErrorHandler journalMoodAnalysisErrorHandler(
            KafkaTemplate<String, Object> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(kafkaTemplate);

        FixedBackOff backOff = new FixedBackOff(2000L, 3L);

        return new DefaultErrorHandler(recoverer, backOff);
    }
    @Bean
    public NewTopic journalMoodAnalysisDeadLetterTopic() {
        return TopicBuilder
                .name("journal-mood-analysis-events.DLT")
                .partitions(1)
                .replicas(1)
                .build();
    }
    @Bean
    public NewTopic journalMoodAnalysisTopic() {
        return TopicBuilder
                .name("journal-mood-analysis-events")
                .partitions(1)
                .replicas(1)
                .build();
    }
}