package ResumeProject.BikeFinance.Controller;


import ResumeProject.BikeFinance.Dto.ReservationResponse;
import ResumeProject.BikeFinance.Dto.ReserveStockRequest;
import ResumeProject.BikeFinance.Dto.StockActionRequest;
import ResumeProject.BikeFinance.Service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * Atomically reserves stock in Redis and creates a 5-minute hold in PostgreSQL.
     * Requires Idempotency-Key header to prevent double-reservations on network retries.
     */
    @PostMapping("/reserve")
    public ResponseEntity<ReservationResponse> reserveStock(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ReserveStockRequest request) {

        ReservationResponse response = inventoryService.reserveStock(idempotencyKey, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Called once payment/COD order placement succeeds. Permanently deducts reserved stock.
     */
    @PostMapping("/confirm")
    public ResponseEntity<ReservationResponse> confirmReservation(
            @Valid @RequestBody StockActionRequest request) {

        ReservationResponse response = inventoryService.confirmReservation(request.orderRefId());
        return ResponseEntity.ok(response);
    }

    /**
     * Called if payment fails or the user cancels during checkout.
     * Returns stock back to Redis and PostgreSQL available_qty.
     */
    @PostMapping("/release")
    public ResponseEntity<ReservationResponse> releaseReservation(
            @Valid @RequestBody StockActionRequest request) {

        ReservationResponse response = inventoryService.releaseReservation(request.orderRefId());
        return ResponseEntity.ok(response);
    }
}