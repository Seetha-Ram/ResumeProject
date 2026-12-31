package ResumeProject.BikeFinance.Dto;


import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record DeliverySlotResponse(
        UUID id,
        LocalDate slotDate,
        LocalTime startTime,
        LocalTime endTime,
        int remainingCapacity,
        boolean isAvailable
) {}