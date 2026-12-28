
package net.engineeringdigest.journalApp.repository;

import net.engineeringdigest.journalApp.entities.OutboxEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

import org.bson.types.ObjectId;

public interface OutboxEventRepository
        extends MongoRepository<OutboxEvent, ObjectId> {
    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(String status);
}
