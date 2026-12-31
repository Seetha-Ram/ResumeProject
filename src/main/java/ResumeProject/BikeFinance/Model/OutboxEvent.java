package ResumeProject.BikeFinance.Model;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events", indexes = {
        @Index(name = "idx_outbox_status_created", columnList = "status, created_at")
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "aggregate_type", nullable = false, length = 50)
    private String aggregateType; // e.g., "ORDER"

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;     // orderId

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;     // e.g., "ORDER_PLACED"

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;       // JSON string of the event

    @Column(nullable = false, length = 20)
    private String status;        // "PENDING" or "SENT"

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;
}