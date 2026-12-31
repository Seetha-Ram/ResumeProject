package ResumeProject.BikeFinance.Service;




import ResumeProject.BikeFinance.Dto.ReservationResponse;
import ResumeProject.BikeFinance.Dto.ReserveStockRequest;
import ResumeProject.BikeFinance.Exception.InsufficientStockException;
import ResumeProject.BikeFinance.Exception.ResourceNotFoundException;
import ResumeProject.BikeFinance.Model.InventoryStock;
import ResumeProject.BikeFinance.Model.ReservationStatus;
import ResumeProject.BikeFinance.Model.StockReservation;
import ResumeProject.BikeFinance.Repository.InventoryStockRepository;
import ResumeProject.BikeFinance.Repository.StockReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private static final int RESERVATION_TTL_MINUTES = 5;

    private final RedisStockManager redisStockManager;
    private final InventoryStockRepository stockRepository;
    private final StockReservationRepository reservationRepository;

    @Transactional
    public ReservationResponse reserveStock(String idempotencyKey, ReserveStockRequest request) {
        // 1. Idempotency check (handles mobile network retries)
        Optional<StockReservation> existing = reservationRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("Duplicate request detected for idempotencyKey={}", idempotencyKey);
            return mapToResponse(existing.get());
        }

        // 2. Atomic reservation in Redis
        Long redisResult = redisStockManager.tryReserve(request.productId(), request.quantity());

        if (redisResult == -1L) {
            // Cache miss: warm up from PostgreSQL and retry once
            InventoryStock stock = stockRepository.findByProductId(request.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product stock not found: " + request.productId()));
            redisStockManager.setStockIfAbsent(request.productId(), stock.getAvailableQty());
            redisResult = redisStockManager.tryReserve(request.productId(), request.quantity());
        }

        if (redisResult != 1L) {
            throw new InsufficientStockException("Insufficient stock for product: " + request.productId());
        }

        // 3. Persist in PostgreSQL (with compensating Redis rollback on failure)
        try {
            InventoryStock stock = stockRepository.findByProductId(request.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product stock not found: " + request.productId()));

            if (stock.getAvailableQty() < request.quantity()) {
                throw new InsufficientStockException("DB stock mismatch for product: " + request.productId());
            }

            stock.setAvailableQty(stock.getAvailableQty() - request.quantity());
            stock.setReservedQty(stock.getReservedQty() + request.quantity());
            stockRepository.save(stock);

            StockReservation reservation = StockReservation.builder()
                    .idempotencyKey(idempotencyKey)
                    .orderRefId(request.orderRefId())
                    .productId(request.productId())
                    .slotId(request.slotId())
                    .quantity(request.quantity())
                    .status(ReservationStatus.RESERVED)
                    .expiresAt(Instant.now().plus(RESERVATION_TTL_MINUTES, ChronoUnit.MINUTES))
                    .build();

            StockReservation saved = reservationRepository.save(reservation);
            return mapToResponse(saved);

        } catch (Exception ex) {
            // Compensating action: restore Redis so stock is never leaked
            redisStockManager.release(request.productId(), request.quantity());
            log.error("DB reservation failed after Redis decrement. Rolled back Redis for product={}",
                    request.productId(), ex);
            throw ex;
        }
    }

    @Transactional
    public ReservationResponse confirmReservation(UUID orderRefId) {
        StockReservation reservation = reservationRepository.findByOrderRefId(orderRefId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found for order: " + orderRefId));

        if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
            return mapToResponse(reservation); // Idempotent
        }
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Cannot confirm reservation in state: " + reservation.getStatus());
        }

        InventoryStock stock = stockRepository.findByProductId(reservation.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product stock not found"));

        stock.setReservedQty(stock.getReservedQty() - reservation.getQuantity());
        stockRepository.save(stock);

        reservation.setStatus(ReservationStatus.CONFIRMED);
        return mapToResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse releaseReservation(UUID orderRefId) {
        StockReservation reservation = reservationRepository.findByOrderRefId(orderRefId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found for order: " + orderRefId));

        if (reservation.getStatus() == ReservationStatus.RELEASED ||
                reservation.getStatus() == ReservationStatus.EXPIRED) {
            return mapToResponse(reservation); // Idempotent
        }

        InventoryStock stock = stockRepository.findByProductId(reservation.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product stock not found"));

        stock.setAvailableQty(stock.getAvailableQty() + reservation.getQuantity());
        stock.setReservedQty(stock.getReservedQty() - reservation.getQuantity());
        stockRepository.save(stock);

        reservation.setStatus(ReservationStatus.RELEASED);
        StockReservation saved = reservationRepository.save(reservation);

        // Restore in Redis after DB update
        redisStockManager.release(reservation.getProductId(), reservation.getQuantity());
        return mapToResponse(saved);
    }

    private ReservationResponse mapToResponse(StockReservation r) {
        return new ReservationResponse(
                r.getId(),
                r.getOrderRefId(),
                r.getProductId(),
                r.getSlotId(),
                r.getQuantity(),
                r.getStatus().name(),
                r.getExpiresAt()
        );
    }
}
