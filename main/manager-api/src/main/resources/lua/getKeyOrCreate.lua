local value = redis.call('GET', KEYS[1])
-- value If Set Value for Empty
if not value then
    local result = redis.call('SET', KEYS[1], ARGV[1]) 
    -- Inspection ARGV[2] Existence and greater than 0
    local expireTime = tonumber(ARGV[2])
    if expireTime and expireTime > 0 then
        redis.call('EXPIRE', KEYS[1], expireTime)
    end
end
return value