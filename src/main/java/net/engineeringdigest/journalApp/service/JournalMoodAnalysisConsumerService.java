
package net.engineeringdigest.journalApp.service;

import net.engineeringdigest.journalApp.Enum.Sentiment;
import net.engineeringdigest.journalApp.dto.JournalMoodAnalysisMessage;
import net.engineeringdigest.journalApp.dto.MoodAnalysisDTO;
import net.engineeringdigest.journalApp.entities.JournalEntry;
import net.engineeringdigest.journalApp.repository.JournalEntryRepository;

import net.engineeringdigest.journalApp.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class JournalMoodAnalysisConsumerService {

    @Autowired
    private GeminiService geminiService;

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RedisService redisService;

    @KafkaListener(
            topics = "journal-mood-analysis-events",
            groupId = "journal-mood-analysis-group",
            containerFactory = "journalMoodAnalysisKafkaListenerContainerFactory"
    )
    public void consume(JournalMoodAnalysisMessage message) throws Exception {

        try {
            JournalEntry entry = journalEntryRepository
                    .findById(message.getJournalId())
                    .orElse(null);

            if (entry == null) {
                return;
            }

            if (entry.getSentiment() != null) {
                return;
            }

            MoodAnalysisDTO analysis = geminiService.analyzeJournal(
                    entry.getTitle() + "\n" + entry.getContent()
            );

            entry.setSentiment(Sentiment.valueOf(analysis.getSentiment()));
            entry.setEmotions(analysis.getEmotions());

            journalEntryRepository.save(entry);
            userRepository.findByJournalEntries_Id(entry.getId())
                    .ifPresent(user -> redisService.delete("dashboard:" + user.getUserName()));

        } catch (Exception e) {
            throw e;
        }
    }
}