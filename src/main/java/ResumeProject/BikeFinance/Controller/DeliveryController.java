package ResumeProject.BikeFinance.Controller;


import ResumeProject.BikeFinance.Model.DeliveryStatus;
import ResumeProject.BikeFinance.Model.DeliveryTask;
import ResumeProject.BikeFinance.Service.DeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/deliveries")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService ;

    /**
     * Friend pings their current GPS location so Redis Geo knows they are nearby.
     */
    @PostMapping("/friends/{friendId}/location")
    public ResponseEntity updateLocation(
            @PathVariable UUID friendId,
            @RequestParam double lng,
            @RequestParam double lat) {
        deliveryService.updateFriendLocation(friendId, lng, lat);
        return ResponseEntity.ok(Map.of("status", "LOCATION_UPDATED"));
    }

    /**
     * Friend taps "Accept Delivery". Protected by Redis Distributed Lock.
     */
    @PostMapping("/{orderId}/accept")
    public ResponseEntity<DeliveryTask> acceptOrder(
            @PathVariable UUID orderId,
            @RequestParam UUID friendId) {
        return ResponseEntity.ok(deliveryService.acceptOrder(orderId, friendId));
    }

    /**
     * Friend updates live delivery status (PICKED_UP, OUT_FOR_DELIVERY, DELIVERED).
     */
    @PatchMapping("/{orderId}/status")
    public ResponseEntity<DeliveryTask> updateStatus(
            @PathVariable UUID orderId,
            @RequestParam DeliveryStatus status) {
        return ResponseEntity.ok(deliveryService.updateDeliveryStatus(orderId, status));
    }
}