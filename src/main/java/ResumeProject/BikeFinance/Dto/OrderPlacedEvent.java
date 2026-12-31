package ResumeProject.BikeFinance.Dto;


import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderPlacedEvent(
        UUID orderId,
        UUID customerId,
        UUID productId,
        UUID slotId,
        int quantity,
        BigDecimal totalAmount,
        String paymentMode,
        Instant occurredAt
) {}