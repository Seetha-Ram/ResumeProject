package ResumeProject.BikeFinance.Repository;



import ResumeProject.BikeFinance.Model.DeliverySlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DeliverySlotRepository extends JpaRepository<DeliverySlot, UUID> {
    List<DeliverySlot> findBySlotDateOrderByStartTimeAsc(LocalDate slotDate);
}