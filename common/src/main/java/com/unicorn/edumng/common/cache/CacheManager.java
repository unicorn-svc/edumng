package com.unicorn.edumng.common.cache;

import java.time.Duration;
import java.util.Optional;

public interface CacheManager {
    <T> Optional<T> get(String key, Class<T> type);
    <T> void put(String key, T value, Duration ttl);
    void evict(String key);
    boolean exists(String key);
}
