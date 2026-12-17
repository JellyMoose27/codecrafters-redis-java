package server;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RedisStore {
    private final Map<String, StoredValue> values = new ConcurrentHashMap<>();
    private final Map<String, ArrayList<String>> lists = new ConcurrentHashMap<>();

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
        ArrayList<String> listToAdd = lists.get(key);
        if (listToAdd == null) {
            // List does not exist, create a new one
            listToAdd = new ArrayList<>();
            lists.put(key, listToAdd);
        }
        // Otherwise add element into the existing list
        switch (command) {
            case "RPUSH" -> {
                listToAdd.add(value);
            }
            case "LPUSH" -> {
                listToAdd.addFirst(value);
            }
            default -> {
                throw new IOException("Invalid command, expected RPUSH or LPUSH.");
            }
        }
    }

    public String pop(String key) {
        ArrayList<String> listToPop = lists.get(key);
        if (listToPop == null || listToPop.isEmpty()) return null;

        return listToPop.removeFirst();
    }

    public ArrayList<String> getList(String key) {
        ArrayList<String> listToGet = lists.get(key);
        if (listToGet == null) return null;

        return listToGet;
    }
}