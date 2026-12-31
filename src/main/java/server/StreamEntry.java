package server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StreamEntry {
    private final String id;
    private final Map<String, String> pair = new ConcurrentHashMap<>();

    StreamEntry(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public void putIntoPair(String key, String value) {
        pair.put(key, value);
    }

    public String getValue(String key) {
        return pair.get(key);
    }
}