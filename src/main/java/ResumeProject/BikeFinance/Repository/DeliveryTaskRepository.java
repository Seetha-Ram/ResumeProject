package ResumeProject.BikeFinance.Repository;

import ResumeProject.BikeFinance.Model.DeliveryTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DeliveryTaskRepository extends JpaRepository<DeliveryTask, UUID> {
    Optional<DeliveryTask> findByOrderId(UUID orderId);
    boolean existsByOrderId(UUID orderId);
}