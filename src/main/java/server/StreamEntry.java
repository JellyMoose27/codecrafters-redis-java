package server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StreamEntry {
    private final String id;
    private final Map<String, String> pair;

    StreamEntry(String id, Map<String, String> fields) {
        this.id = id;
        this.pair = new ConcurrentHashMap<>(fields);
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