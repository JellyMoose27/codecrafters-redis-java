package server;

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

    public void rpush(String key, String value) {
        ArrayList<String> listToAdd = lists.get(key);
        if (listToAdd == null) {
            // List does not exist, create a new one
            listToAdd = new ArrayList<>();
            listToAdd.add(value);
            lists.put(key, listToAdd);
        }
        // Otherwise append element into the existing list
        else listToAdd.add(value);
    }

    public void lpush(String key, String value) {
        ArrayList<String> listToAdd = lists.get(key);
        if (listToAdd == null) {
            // List does not exist, create a new one
            listToAdd = new ArrayList<>();
            listToAdd.addFirst(value);
            lists.put(key, listToAdd);
        }
        // Otherwise prepend element into the existing list
        else listToAdd.addFirst(value);
    }

    public ArrayList<String> getList(String key) {
        ArrayList<String> listToGet = lists.get(key);
        if (listToGet == null) return null;

        return listToGet;
    }
}