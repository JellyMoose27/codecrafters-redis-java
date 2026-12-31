package server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStream {
    //TODO: Add more features for Stream
    private final Map<String, StreamEntry> entries = new ConcurrentHashMap<>();
    private String latestIdentity = null;

    public void add(String key, String value, String id) {
        StreamEntry entry = entries.get(id);
        entry.putIntoPair(key, value);
    }

    private boolean isValidId(String newId, String latestId) {
        long[] newParts = parseId(newId);
        long[] latestParts = parseId(latestId);

        int millisecondsComparison = Long.compare(newParts[0], latestParts[0]);

        if (millisecondsComparison != 0) {
            return millisecondsComparison > 0;
        }

        return newParts[1] > latestParts[1];
    }

    private long[] parseId(String id) {
        String[] parts = id.split("-", -1);

        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid stream ID format.");
        }

        try {
            long milliseconds = Long.parseLong(parts[0]);
            long sequence = Long.parseLong(parts[1]);

            if (milliseconds < 0 || sequence < 0) {
                throw new IllegalArgumentException("Stream ID components cannot be negative.");
            }

            return new long[]{milliseconds, sequence};
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Stream ID components must be valid integers.", e);
        }
    }

    public synchronized String appendEntry(String id, Map<String, String> fields) {
        parseId(id);

        if (entries.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate stream ID.");
        }

        if (this.latestIdentity != null && !isValidId(id, this.latestIdentity)) {
            throw new IllegalArgumentException("ID must be greater than the latest ID.");
        }

        StreamEntry newEntry = new StreamEntry(id, fields);

        entries.put(id, newEntry);
        this.latestIdentity = id;

        return id;
    }
}