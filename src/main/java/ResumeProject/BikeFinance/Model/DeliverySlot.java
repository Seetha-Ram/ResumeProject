package ResumeProject.BikeFinance.Model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "delivery_slots", uniqueConstraints = {
        @UniqueConstraint(name = "uk_slot_date_time", columnNames = {"slot_date", "start_time", "end_time"})
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class DeliverySlot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "max_orders", nullable = false)
    private int maxOrders;

    @Column(name = "booked_orders", nullable = false)
    @Builder.Default
    private int bookedOrders = 0;

    @Version
    @Column(nullable = false)
    private Integer version; // Optimistic locking

    public int getRemainingCapacity() {
        return Math.max(0, maxOrders - bookedOrders);
    }
}