package ru.arman.config.redis;

import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class ContactOtpRedisScripts {
    public static final DefaultRedisScript<Long> RESEND_SCRIPT =
            new DefaultRedisScript<>("""
                    if redis.call('EXISTS', KEYS[2]) == 1 then
                        return -1
                    end

                    local count = tonumber(redis.call('GET', KEYS[3]) or '0')
                    local maxResends = tonumber(ARGV[4])

                    if count >= maxResends then
                        return -2
                    end

                    redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[2])
                    redis.call('SET', KEYS[2], '1', 'PX', ARGV[3])

                    count = redis.call('INCR', KEYS[3])

                    if count == 1 then
                        redis.call('PEXPIRE', KEYS[3], ARGV[5])
                    end

                    return count
                    """, Long.class);

    public static final DefaultRedisScript<Long> VERIFY_SCRIPT =
            new DefaultRedisScript<>("""
                    local storedHash = redis.call('GET', KEYS[1])

                    if not storedHash then
                        return -2
                    end

                    local maxAttempts = tonumber(ARGV[2])
                    local attempts = tonumber(redis.call('GET', KEYS[2]) or '0')

                    if attempts >= maxAttempts then
                        redis.call('DEL', KEYS[1], KEYS[2])
                        return -1
                    end

                    local isValid = false

                    if string.len(storedHash) == string.len(ARGV[1]) then
                        local diff = 0

                        for i = 1, string.len(storedHash) do
                            diff = diff + math.abs(
                                string.byte(storedHash, i) -
                                string.byte(ARGV[1], i)
                            )
                        end

                        isValid = (diff == 0)
                    end

                    if isValid then
                        redis.call('DEL', KEYS[1], KEYS[2])
                        return 1
                    end

                    attempts = redis.call('INCR', KEYS[2])

                    if attempts == 1 then
                        redis.call('PEXPIRE', KEYS[2], ARGV[3])
                    end

                    if attempts >= maxAttempts then
                        redis.call('DEL', KEYS[1], KEYS[2])
                        return -1
                    end

                    return 0
                    """, Long.class);
}