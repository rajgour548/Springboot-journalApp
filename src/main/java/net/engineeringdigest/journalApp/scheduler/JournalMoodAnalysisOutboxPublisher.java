package net.engineeringdigest.journalApp.scheduler;

import net.engineeringdigest.journalApp.dto.JournalMoodAnalysisMessage;
import net.engineeringdigest.journalApp.entities.OutboxEvent;
import net.engineeringdigest.journalApp.repository.OutboxEventRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class JournalMoodAnalysisOutboxPublisher {

    private static final String TOPIC = "journal-mood-analysis-events";

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        List<OutboxEvent> pendingEvents =
                outboxEventRepository
                        .findByStatusOrderByCreatedAtAsc("PENDING");

        for (OutboxEvent event : pendingEvents) {
            try {
                JournalMoodAnalysisMessage message =
                        new JournalMoodAnalysisMessage(event.getAggregateId());

                kafkaTemplate.send(
                        TOPIC,
                        event.getAggregateId(),
                        message
                ).get(10, TimeUnit.SECONDS);

                event.setStatus("PUBLISHED");
                event.setPublishedAt(LocalDateTime.now());

                outboxEventRepository.save(event);

            } catch (Exception e) {
                System.err.println(
                        "Failed to publish journal mood event: "
                                + e.getMessage()
                );
            }
        }
    }
}