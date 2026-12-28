
package net.engineeringdigest.journalApp.entities;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "outbox_events")
@Data
@NoArgsConstructor
public class OutboxEvent {

    @Id
    private ObjectId id;

    private String eventType;

    private String aggregateId;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime publishedAt;
}
