package ResumeProject.BikeFinance.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisDispatchManager {

    private static final String FRIENDS_GEO_KEY = "friends:locations";
    private static final String LOCK_PREFIX = "lock:delivery:";
    private static final Duration LOCK_TTL = Duration.ofSeconds(5);

    private final StringRedisTemplate redisTemplate;

    /**
     * Updates a friend's live GPS location in Redis (GEOADD).
     */
    public void updateFriendLocation(UUID friendId, double longitude, double latitude) {
        redisTemplate.opsForGeo().add(
                FRIENDS_GEO_KEY,
                new Point(longitude, latitude),
                friendId.toString()
        );
        log.debug("Updated location for friend={} at ({}, {})", friendId, latitude, longitude);
    }

    /**
     * Finds online friends within the given radius in kilometers (GEORADIUS / GEOSEARCH).
     */
    public List<String> findNearbyFriends(double longitude, double latitude, double radiusKm) {
        Circle within = new Circle(new Point(longitude, latitude), new Distance(radiusKm, Metrics.KILOMETERS));
        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(FRIENDS_GEO_KEY, within);

        if (results == null) {
            return Collections.emptyList();
        }
        return results.getContent().stream()
                .map(r -> r.getContent().getName())
                .toList();
    }

    /**
     * Atomic distributed lock: SET lock:delivery:{orderId} {friendId} NX PX 5000.
     * Returns true ONLY for the first friend who taps "Accept".
     */
    public boolean tryClaimOrderLock(UUID orderId, UUID friendId) {
        String lockKey = LOCK_PREFIX + orderId;
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, friendId.toString(), LOCK_TTL);
        return Boolean.TRUE.equals(acquired);
    }

    /**
     * Releases the lock only if the current caller owns it.
     */
    public void releaseClaimLock(UUID orderId, UUID friendId) {
        String lockKey = LOCK_PREFIX + orderId;
        String currentOwner = redisTemplate.opsForValue().get(lockKey);
        if (friendId.toString().equals(currentOwner)) {
            redisTemplate.delete(lockKey);
        }
    }
}