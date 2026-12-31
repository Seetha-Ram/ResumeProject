package ResumeProject.BikeFinance.client;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(@Value("${app.inventory-service-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public void reserveStock(String idempotencyKey, UUID orderRefId, UUID productId, UUID slotId, int quantity) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("orderRefId", orderRefId);
        body.put("productId", productId);
        body.put("slotId", slotId);
        body.put("quantity", quantity);

        restClient.post()
                .uri("/api/v1/inventory/reserve")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    public void confirmStock(UUID orderRefId) {
        restClient.post()
                .uri("/api/v1/inventory/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("orderRefId", orderRefId))
                .retrieve()
                .toBodilessEntity();
    }

    public void releaseStock(UUID orderRefId) {
        try {
            restClient.post()
                    .uri("/api/v1/inventory/release")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("orderRefId", orderRefId))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Saga compensation: released stock for orderRefId={}", orderRefId);
        } catch (Exception ex) {
            log.error("Failed to release stock for orderRefId={} during compensation", orderRefId, ex);
        }
    }
}