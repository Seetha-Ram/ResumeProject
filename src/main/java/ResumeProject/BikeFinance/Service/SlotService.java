package ResumeProject.BikeFinance.Service;


import ResumeProject.BikeFinance.Dto.DeliverySlotResponse;
import ResumeProject.BikeFinance.Model.DeliverySlot;
import ResumeProject.BikeFinance.Repository.DeliverySlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SlotService {

    private final DeliverySlotRepository slotRepository;

    public List<DeliverySlotResponse> getSlotsForDate(LocalDate date) {
        List<DeliverySlot> slots = slotRepository.findBySlotDateOrderByStartTimeAsc(date);

        return slots.stream()
                .map(slot -> new DeliverySlotResponse(
                        slot.getId(),
                        slot.getSlotDate(),
                        slot.getStartTime(),
                        slot.getEndTime(),
                        slot.getRemainingCapacity(),
                        slot.getRemainingCapacity() > 0
                ))
                .toList();
    }
}