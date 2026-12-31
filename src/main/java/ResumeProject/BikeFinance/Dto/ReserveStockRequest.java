package ResumeProject.BikeFinance.Dto;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ReserveStockRequest(
        @NotNull(message = "Order reference ID is required")
        UUID orderRefId,

        @NotNull(message = "Product ID is required")
        UUID productId,

        UUID slotId, // Nullable for Blinkit-style instant orders

        @Min(value = 1, message = "Quantity must be at least 1")
        int quantity
) {}