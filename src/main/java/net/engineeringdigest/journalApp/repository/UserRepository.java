package net.engineeringdigest.journalApp.repository;

import net.engineeringdigest.journalApp.entities.JournalEntry;
import net.engineeringdigest.journalApp.entities.User;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends MongoRepository<User,String> {
    User findByUserName( String username);
    long deleteByUserName(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUserName(String UserName);
    Optional<User> findByGoogleSubject(String googleSubject);
    List<User> findBySentimentAnalysisTrueAndEmailRegex(String email);
    Optional<User> findByJournalEntries_Id(ObjectId journalEntryId);
}
