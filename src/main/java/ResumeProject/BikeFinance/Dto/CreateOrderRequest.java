package ResumeProject.BikeFinance.Dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateOrderRequest(
        @NotNull UUID customerId,
        @NotNull UUID productId,
        UUID slotId, // null = Instant (Blinkit-style), non-null = Scheduled (Picnic-style)
        @Min(1) int quantity,
        @NotNull @DecimalMin("0.01") BigDecimal totalAmount,
        @NotBlank String paymentMode // "COD" or "UPI"
) {}