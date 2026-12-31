package ResumeProject.BikeFinance.Controller;


import ResumeProject.BikeFinance.Dto.DeliverySlotResponse;
import ResumeProject.BikeFinance.Service.SlotService;


import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/slots")
@RequiredArgsConstructor
public class SlotController {

    private final SlotService slotService;

    @GetMapping
    public ResponseEntity<List<DeliverySlotResponse>> getAvailableSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok((List<DeliverySlotResponse>) slotService.getSlotsForDate(date));
    }
}