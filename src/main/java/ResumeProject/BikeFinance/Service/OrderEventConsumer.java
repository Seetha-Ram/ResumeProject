package ResumeProject.BikeFinance.Service;


import ResumeProject.BikeFinance.Dto.OrderPlacedEvent;
import ResumeProject.BikeFinance.Repository.DeliveryTaskRepository;
import ResumeProject.BikeFinance.Model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    // Default village center coordinates (longitude, latitude)
    private static final double VILLAGE_LNG = 80.6480;
    private static final double VILLAGE_LAT = 16.5062;
    private static final double SEARCH_RADIUS_KM = 3.0;

    private final DeliveryTaskRepository deliveryTaskRepository;
    private final RedisDispatchManager redisDispatchManager;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-events", groupId = "delivery-service-group")
    public void onOrderPlaced(String payload) {
        try {
            OrderPlacedEvent event = objectMapper.readValue(payload, OrderPlacedEvent.class);

            // Idempotency guard: ignore if Kafka redelivers this orderId
            if (deliveryTaskRepository.existsByOrderId(event.orderId())) {
                log.info("Duplicate ORDER_PLACED event ignored for orderId={}", event.orderId());
                return;
            }

            DeliveryTask task = DeliveryTask.builder()
                    .orderId(event.orderId())
                    .customerId(event.customerId())
                    .status(DeliveryStatus.BROADCASTED)
                    .build();
            deliveryTaskRepository.save(task);

            List<String> nearbyFriends = redisDispatchManager.findNearbyFriends(
                    VILLAGE_LNG, VILLAGE_LAT, SEARCH_RADIUS_KM
            );

            log.info("Broadcasting orderId={} to {} nearby friends: {}",
                    event.orderId(), nearbyFriends.size(), nearbyFriends);

            messagingTemplate.convertAndSend("/topic/delivery-alerts", Optional.of(Map.of(
                    "orderId", event.orderId().toString(),
                    "status", "BROADCASTED",
                    "nearbyFriends", nearbyFriends,
                    "totalAmount", event.totalAmount(),
                    "paymentMode", event.paymentMode()
            )));

        } catch (Exception ex) {
            log.error("Failed to process order-events payload: {}", payload, ex);
        }
    }
}