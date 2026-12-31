package server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStream {
    private final Map<String, StreamEntry> entries = new ConcurrentHashMap<>();

    public void add(String key, String value, String id) {
        StreamEntry entry = entries.get(id);
        entry.putIntoPair(key, value);
    }

    public String appendEntry(String id, String key, String value) {
        if (entries.put(id, new StreamEntry(id)) != null) return id;
        return null;
    }
}