package ResumeProject.BikeFinance.Service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.UUID;

@Slf4j
@Component
public class RedisStockManager {

    private static final String STOCK_KEY_PREFIX = "stock:";
    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> reserveScript;

    public RedisStockManager(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.reserveScript = new DefaultRedisScript<>();
        this.reserveScript.setLocation(new ClassPathResource("scripts/reserve_stock.lua"));
        this.reserveScript.setResultType(Long.class);
    }

    /**
     * @return  1 if reserved, 0 if out of stock, -1 if key missing in cache
     */
    public Long tryReserve(UUID productId, int quantity) {
        String key = STOCK_KEY_PREFIX + productId;
        Long result = redisTemplate.execute(
                reserveScript,
                Collections.singletonList(key),
                String.valueOf(quantity)
        );
        return result != null ? result : -1L;
    }

    /**
     * Compensating action: restores stock in Redis if DB write fails,
     * payment fails, or reservation expires.
     */
    public void release(UUID productId, int quantity) {
        String key = STOCK_KEY_PREFIX + productId;
        redisTemplate.opsForValue().increment(key, quantity);
        log.debug("Restored {} units to Redis key {}", quantity, key);
    }

    /**
     * Warms up Redis from PostgreSQL if the key was evicted or missing.
     */
    public void setStockIfAbsent(UUID productId, int availableQty) {
        String key = STOCK_KEY_PREFIX + productId;
        redisTemplate.opsForValue().setIfAbsent(key, String.valueOf(availableQty));
    }
}
