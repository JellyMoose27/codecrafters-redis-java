package server;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;

public class RedisStore {
    private final Map<String, StoredValue> values = new ConcurrentHashMap<>();
    private final Map<String, ListState> lists = new ConcurrentHashMap<>();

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

    public void push(String key, String value, String command) throws IOException {
        ListState listToAdd = getOrCreateListState(key);
        // Otherwise add element into the existing list
        switch (command) {
            case "RPUSH" -> {
                listToAdd.push(value);
            }
            case "LPUSH" -> {
                listToAdd.pushFirst(value);
            }
            default -> {
                throw new IOException("Invalid command, expected RPUSH or LPUSH.");
            }
        }
    }

    public ListState getOrCreateListState(String key) {
        return lists.computeIfAbsent(key, k -> new ListState());
    }

    public String pop(String key) {
        ListState listToPop = lists.get(key);
        if (listToPop == null) return null;

        return listToPop.pop();
    }

    public String blockingPop(String key, Duration timeout) throws InterruptedException, ExecutionException {
        ListState list = getOrCreateListState(key);
        return list.popOrWait(timeout);
    }

    public int listSize(String key) {
        ListState list = lists.get(key);
        if (list == null) return 0;

        return list.size();
    }

    // public Boolean isSet(String value) {

    // }

    // public Boolean isZSet(String value) {

    // }

    // public Boolean isHash(String value) {

    // }

    // public Boolean isStream(String value) {

    // }

    // public Boolean isVectorset(String value) {

    // }

    public String getType(String value) {
        if (lists.containsKey(value)) return "list";
        // if (isSet(value)) return "set";
        // if (isZSet(value)) return "zset";
        // if (isHash(value)) return "hash";
        // if (isStream(value)) return "stream";
        // if (isVectorset(value)) return "vectorset";
        if (values.containsKey(value)) return "string";
        return "none";
    }
}