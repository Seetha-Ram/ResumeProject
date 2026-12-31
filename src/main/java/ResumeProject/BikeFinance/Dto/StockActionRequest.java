package ResumeProject.BikeFinance.Dto;


import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StockActionRequest(
        @NotNull(message = "Order reference ID is required")
        UUID orderRefId
) {}