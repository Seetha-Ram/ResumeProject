package ResumeProject.BikeFinance.Repository;


import ResumeProject.BikeFinance.Model.ReservationStatus;
import ResumeProject.BikeFinance.Model.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockReservationRepository extends JpaRepository<StockReservation, UUID> {
    Optional<StockReservation> findByIdempotencyKey(String idempotencyKey);
    Optional<StockReservation> findByOrderRefId(UUID orderRefId);
    List<StockReservation> findByStatusAndExpiresAtBefore(ReservationStatus status, Instant now);
}