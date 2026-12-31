package ResumeProject.BikeFinance.Dto;


import java.time.Instant;
import java.util.UUID;

public record ReservationResponse(
        UUID reservationId,
        UUID orderRefId,
        UUID productId,
        UUID slotId,
        int quantity,
        String status,      // RESERVED, CONFIRMED, RELEASED, EXPIRED
        Instant expiresAt
) {}