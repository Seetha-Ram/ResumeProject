package ResumeProject.BikeFinance.Service;


import ResumeProject.BikeFinance.Model.OutboxEvent;
import ResumeProject.BikeFinance.Repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisherJob {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.kafka.topics.order-events}")
    private String orderEventsTopic;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> pendingEvents = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc("PENDING");
        if (pendingEvents.isEmpty()) {
            return;
        }

        for (OutboxEvent event : pendingEvents) {
            try {
                // Using aggregateId (orderId) as Kafka key guarantees ordering per order
                kafkaTemplate.send(orderEventsTopic, event.getAggregateId().toString(), event.getPayload()).get();
                event.setStatus("SENT");
                event.setSentAt(Instant.now());
                outboxEventRepository.save(event);
                log.info("Published outbox event id={} type={} to topic={}",
                        event.getId(), event.getEventType(), orderEventsTopic);
            } catch (Exception ex) {
                log.error("Failed to publish outbox event id={}. Will retry on next poll.", event.getId(), ex);
            }
        }
    }
}