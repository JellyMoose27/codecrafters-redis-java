package server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStore {
    private final Map<String, StoredValue> values = new ConcurrentHashMap<>();

    public void set(String key, String value) {
        values.put(key, new StoredValue(value, 0));
    }

    public void set(String key, String value, long expiry) {
        // Convert duration into a timestamp
        long expiresAt = Math.addExact(System.currentTimeMillis(), expiry);
        values.put(key, new StoredValue(value, expiresAt));
    }
 
    public String get(String key) {
        StoredValue valueToGet = values.get(key);
        if (valueToGet == null) return null;

        long expiry = valueToGet.expiresAt();

        // Has the key expired yet?
        // currentTimeMillis() is a timestamp, so expiry must also be a timestamp
        if (expiry != 0 && valueToGet.isExpired(System.currentTimeMillis())) {
            values.remove(key, valueToGet);
            return null;
        } 
        else return valueToGet.value();
    }
}