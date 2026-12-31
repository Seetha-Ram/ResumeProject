package ResumeProject.BikeFinance.Dto;


import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        UUID customerId,
        UUID productId,
        UUID slotId,
        int quantity,
        BigDecimal totalAmount,
        String status,
        String paymentMode,
        Instant createdAt
) {}