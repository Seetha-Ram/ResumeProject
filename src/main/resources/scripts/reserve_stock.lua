-- KEYS[1]: stock:{productId}
-- ARGV[1]: requested quantity (positive integer)

local current_stock = tonumber(redis.call('GET', KEYS[1]))

if current_stock == nil then
    return -1 -- Key not loaded in Redis (Cache miss / needs DB warm-up)
end

local requested = tonumber(ARGV[1])

if current_stock >= requested then
    redis.call('DECRBY', KEYS[1], requested)
    return 1 -- Success: Stock reserved
else
    return 0 -- Conflict: Insufficient stock
end