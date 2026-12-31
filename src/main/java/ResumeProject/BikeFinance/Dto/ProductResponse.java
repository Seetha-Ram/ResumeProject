package ResumeProject.BikeFinance.Dto;


import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String category,
        BigDecimal price,
        String unit,
        int availableQty,
        boolean isActive
) {}