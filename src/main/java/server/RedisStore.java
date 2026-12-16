package server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStore {
    private final Map<String, String> values = new ConcurrentHashMap<>();

    public void set(String key, String value) {
        values.put(key, value);
    }

    public String get(String key) {
        return values.get(key);
    }
}