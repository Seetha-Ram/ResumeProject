package ResumeProject.BikeFinance.Service;


import ResumeProject.BikeFinance.Model.DeliveryStatus;
import ResumeProject.BikeFinance.Model.DeliveryTask;
import ResumeProject.BikeFinance.Exception.ResourceNotFoundException;
import ResumeProject.BikeFinance.Repository.DeliveryTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryService {

    private final DeliveryTaskRepository deliveryTaskRepository;
    private final RedisDispatchManager redisDispatchManager;
    private final SimpMessagingTemplate messagingTemplate;

    public void updateFriendLocation(UUID friendId, double longitude, double latitude) {
        redisDispatchManager.updateFriendLocation(friendId, longitude, latitude);
    }

    @Transactional
    public DeliveryTask acceptOrder(UUID orderId, UUID friendId) {
        // 1. Atomic Redis Distributed Lock — only ONE friend wins
        boolean lockAcquired = redisDispatchManager.tryClaimOrderLock(orderId, friendId);
        if (!lockAcquired) {
            throw new IllegalStateException("Order is currently being claimed by another rider. Try another order.");
        }

        try {
            DeliveryTask task = deliveryTaskRepository.findByOrderId(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found for order: " + orderId));

            if (task.getStatus() != DeliveryStatus.BROADCASTED) {
                throw new IllegalStateException("Order already claimed with status: " + task.getStatus());
            }

            task.setAssignedFriendId(friendId);
            task.setStatus(DeliveryStatus.ASSIGNED);
            DeliveryTask saved = deliveryTaskRepository.save(task);

            // 2. Push live status update to the customer's tracking screen
            messagingTemplate.convertAndSend("/topic/orders/" + orderId, Optional.of(Map.of(
                    "orderId", orderId.toString(),
                    "friendId", friendId.toString(),
                    "status", "ASSIGNED"
            )));

            return saved;
        } finally {
            redisDispatchManager.releaseClaimLock(orderId, friendId);
        }
    }

    @Transactional
    public DeliveryTask updateDeliveryStatus(UUID orderId, DeliveryStatus newStatus) {
        DeliveryTask task = deliveryTaskRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found for order: " + orderId));

        task.setStatus(newStatus);
        DeliveryTask saved = deliveryTaskRepository.save(task);

        messagingTemplate.convertAndSend("/topic/orders/" + orderId, Optional.of(Map.of(
                "orderId", orderId.toString(),
                "status", newStatus.name()
        )));

        return saved;
    }
}