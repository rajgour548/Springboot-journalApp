package net.engineeringdigest.journalApp.service;

import lombok.extern.slf4j.Slf4j;
import net.engineeringdigest.journalApp.Enum.Sentiment;
import net.engineeringdigest.journalApp.dto.JournalMoodAnalysisMessage;
import net.engineeringdigest.journalApp.dto.MoodAnalysisDTO;
import net.engineeringdigest.journalApp.entities.JournalEntry;
import net.engineeringdigest.journalApp.repository.JournalEntryRepository;
import net.engineeringdigest.journalApp.service.GeminiService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class JournalMoodAnalysisConsumerService {

    @Autowired
    private GeminiService geminiService;

    @Autowired
    private JournalEntryRepository journalEntryRepository;


    @KafkaListener(
            topics = "journal-mood-analysis-events",
            groupId = "journal-mood-analysis-group",
            containerFactory = "journalMoodAnalysisKafkaListenerContainerFactory"
    )
    public void consume(JournalMoodAnalysisMessage message) throws Exception {

        log.info("Received journal mood analysis message: {}", message);

        try {
            log.info("Fetching journal with ID: {}", message.getJournalId());

            JournalEntry entry = journalEntryRepository
                    .findById(message.getJournalId())
                    .orElse(null);

            if (entry == null) {
                log.warn("Journal not found for ID: {}", message.getJournalId());
                return;
            }

            log.info("Journal fetched successfully: {}", entry.getId());

            if (entry.getSentiment() != null) {
                log.info("Journal already analyzed. Skipping: {}", entry.getId());
                return;
            }

            log.info("Calling Gemini for journal ID: {}", entry.getId());

            MoodAnalysisDTO analysis = geminiService.analyzeJournal(
                    entry.getTitle() + "\n" + entry.getContent()
            );

            log.info("Gemini analysis successful. Sentiment: {}, Emotions: {}",
                    analysis.getSentiment(), analysis.getEmotions());

            entry.setSentiment(Sentiment.valueOf(analysis.getSentiment()));
            entry.setEmotions(analysis.getEmotions());

            log.info("Saving analysis for journal ID: {}", entry.getId());

            journalEntryRepository.save(entry);

            log.info("Journal mood analysis completed successfully: {}", entry.getId());

        } catch (Exception e) {
            log.error("Journal mood analysis failed for journal ID: {}. Error: {}",
                    message.getJournalId(), e.getMessage(), e);
            throw e;
        }
    }

}