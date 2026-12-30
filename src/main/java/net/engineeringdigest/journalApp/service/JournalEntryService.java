
package net.engineeringdigest.journalApp.service;


import net.engineeringdigest.journalApp.dto.JournalEntryRequest;
import net.engineeringdigest.journalApp.entities.JournalEntry;
import net.engineeringdigest.journalApp.entities.User;
import net.engineeringdigest.journalApp.exception.ResourceNotFoundException;
import net.engineeringdigest.journalApp.repository.JournalEntryRepository;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import net.engineeringdigest.journalApp.entities.OutboxEvent;
import net.engineeringdigest.journalApp.repository.OutboxEventRepository;


import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;


@Service
public class JournalEntryService {
    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private GeminiService geminiService;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private RedisService redisService;

    @Transactional
    public JournalEntry saveEntry(JournalEntryRequest request, String username) {

        User user = getUserOrThrow(username);

        JournalEntry myentry = new JournalEntry();
        user.setSentimentAnalysis(true);
        myentry.setTitle(request.getTitle());
        myentry.setContent(request.getContent());
        myentry.setDate(LocalDateTime.now());

        JournalEntry savedEntry = journalEntryRepository.save(myentry);

        user.getJournalEntries().add(savedEntry);
        userService.saveUser(user);

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setEventType("JOURNAL_MOOD_ANALYSIS");
        outboxEvent.setAggregateId(savedEntry.getId().toString());
        outboxEvent.setStatus("PENDING");
        outboxEvent.setCreatedAt(LocalDateTime.now());

        outboxEventRepository.save(outboxEvent);

        redisService.delete("dashboard:" + username);
        return savedEntry;
    }


    public List<JournalEntry> getAll(String username) {

        User user = getUserOrThrow(username);

        if (user.getJournalEntries() == null) {
            return Collections.emptyList();
        }

        return user.getJournalEntries();
    }
    public JournalEntry getJournalEntryByIdAndUsername(
            ObjectId id, String username) {

        User user = getUserOrThrow(username);

        boolean belongsToUser =
                user.getJournalEntries() != null
                        && user.getJournalEntries().stream()
                        .anyMatch(entry -> entry.getId().equals(id));

        if (!belongsToUser) {
            throw new ResourceNotFoundException(
                    "Journal entry not found");
        }

        return journalEntryRepository.findById(String.valueOf(id))
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Journal entry not found"));
    }

    @Transactional
    public void deleteById(ObjectId myId, String username) {

        User user = getUserOrThrow(username);

        if (user.getJournalEntries() == null) {
            throw new ResourceNotFoundException("Journal entry not found");
        }

        boolean check = user.getJournalEntries()
                .removeIf(x -> x.getId().equals(myId));

        if (!check) {
            throw new ResourceNotFoundException(
                    "Journal entry not found");
        }

        userService.saveUser(user);

        journalEntryRepository.deleteById(String.valueOf(myId));
        redisService.delete("dashboard:" + username);
    }
    @Transactional
    public JournalEntry updateEntryById(
            ObjectId id, String username, JournalEntryRequest request) {

        User user = getUserOrThrow(username);

        boolean belongsToUser =
                user.getJournalEntries() != null
                        && user.getJournalEntries().stream()
                        .anyMatch(entry -> entry.getId().equals(id));

        if (!belongsToUser) {
            throw new ResourceNotFoundException(
                    "Journal entry not found");
        }

        JournalEntry oldEntry = journalEntryRepository.findById(String.valueOf(id))
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Journal entry not found"));

        if (request.getTitle() != null
                && !request.getTitle().trim().isEmpty()) {
            oldEntry.setTitle(request.getTitle());
        }

        if (request.getContent() != null
                && !request.getContent().trim().isEmpty()) {
            oldEntry.setContent(request.getContent());
        }

        // Clear previous mood analysis.
        oldEntry.setSentiment(null);
        oldEntry.setEmotions(null);

        JournalEntry updatedEntry = journalEntryRepository.save(oldEntry);

        // Create Outbox event for asynchronous mood analysis.
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setEventType("JOURNAL_MOOD_ANALYSIS");
        outboxEvent.setAggregateId(updatedEntry.getId().toString());
        outboxEvent.setStatus("PENDING");
        outboxEvent.setCreatedAt(LocalDateTime.now());

        outboxEventRepository.save(outboxEvent);

        redisService.delete("dashboard:" + username);

        return updatedEntry;
    }
    private User getUserOrThrow(String username) {
        User user = userService.findByUserName(username);

        if (user == null) {
            throw new ResourceNotFoundException("User not found");
        }

        return user;
    }

}
