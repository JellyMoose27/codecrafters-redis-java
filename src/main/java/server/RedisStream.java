package server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStream {
    private final String id;
    private final Map<String, String> stream = new ConcurrentHashMap<>();

    RedisStream(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public void addToStream(String key, String value) {
        stream.put(key, value);
    }
}