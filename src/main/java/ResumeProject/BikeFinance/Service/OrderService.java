package ResumeProject.BikeFinance.Service;


import ResumeProject.BikeFinance.Dto.CreateOrderRequest;
import ResumeProject.BikeFinance.Dto.OrderPlacedEvent;
import ResumeProject.BikeFinance.Dto.OrderResponse;
import ResumeProject.BikeFinance.Model.Order;
import ResumeProject.BikeFinance.Model.OrderStatus;
import ResumeProject.BikeFinance.Model.OutboxEvent;
import ResumeProject.BikeFinance.Repository.OrderRepository;
import ResumeProject.BikeFinance.Repository.OutboxEventRepository;
import ResumeProject.BikeFinance.client.InventoryClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final InventoryClient inventoryClient;
    private final ObjectMapper objectMapper;

    public OrderResponse placeOrder(String idempotencyKey, CreateOrderRequest request) {
        // 1. Idempotency check
        Optional<Order> existing = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("Duplicate order request for idempotencyKey={}", idempotencyKey);
            return mapToResponse(existing.get());
        }

        UUID orderId = UUID.randomUUID();

        // 2. Reserve stock in Inventory Service (Phase 1)
        inventoryClient.reserveStock(
                idempotencyKey,
                orderId,
                request.productId(),
                request.slotId(),
                request.quantity()
        );

        // 3. Save Order + Outbox Event atomically (Saga compensation if this fails)
        try {
            Order savedOrder = saveOrderAndOutbox(orderId, idempotencyKey, request);
            inventoryClient.confirmStock(savedOrder.getId());
            return mapToResponse(savedOrder);
        } catch (Exception ex) {
            log.error("Order creation failed after stock reservation. Triggering Saga release for orderId={}", orderId, ex);
            inventoryClient.releaseStock(orderId);
            throw ex;
        }
    }

    @Transactional
    protected Order saveOrderAndOutbox(UUID orderId, String idempotencyKey, CreateOrderRequest request) {
        Order order = Order.builder()
                .id(orderId)
                .idempotencyKey(idempotencyKey)
                .customerId(request.customerId())
                .productId(request.productId())
                .slotId(request.slotId())
                .quantity(request.quantity())
                .totalAmount(request.totalAmount())
                .status(OrderStatus.PLACED)
                .paymentMode(request.paymentMode().toUpperCase())
                .build();

        Order savedOrder = orderRepository.save(order);

        OrderPlacedEvent event = new OrderPlacedEvent(
                savedOrder.getId(),
                savedOrder.getCustomerId(),
                savedOrder.getProductId(),
                savedOrder.getSlotId(),
                savedOrder.getQuantity(),
                savedOrder.getTotalAmount(),
                savedOrder.getPaymentMode(),
                Instant.now()
        );

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .aggregateType("ORDER")
                .aggregateId(savedOrder.getId())
                .eventType("ORDER_PLACED")
                .payload(toJson(event))
                .status("PENDING")
                .build();

        outboxEventRepository.save(outboxEvent);
        return savedOrder;
    }

    public OrderResponse getOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        return mapToResponse(order);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new IllegalStateException();
        }
    }

    private OrderResponse mapToResponse(Order o) {
        return new OrderResponse(
                o.getId(),
                o.getCustomerId(),
                o.getProductId(),
                o.getSlotId(),
                o.getQuantity(),
                o.getTotalAmount(),
                o.getStatus().name(),
                o.getPaymentMode(),
                o.getCreatedAt()
        );
    }
}
