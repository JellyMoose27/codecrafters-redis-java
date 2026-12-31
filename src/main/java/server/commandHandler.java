package server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.HashMap;
import java.util.Map;

public class commandHandler {
    static private final String NEW_LINE = "\r\n";

    static public String handlePing(List<String> bulkArrays) throws IOException {
        if (bulkArrays.size() != 1) {
            throw new IOException("PING expects no arguments.");
        }

        return "+PONG\r\n";
    }

    static public String handleEcho(List<String> bulkArrays) throws IOException {
        if (bulkArrays.size() != 2 || bulkArrays.get(1) == null) {
            throw new IOException("ECHO expects one non-null argument.");
        }

        String message = bulkArrays.get(1);
        int byteLength = message.getBytes(StandardCharsets.UTF_8).length;

        return "$" + byteLength + NEW_LINE + message + NEW_LINE;
    }

    static public String handleSet(List<String> bulkArrays, RedisStore storage) throws IOException {
        if (bulkArrays.size() < 3 ||
                bulkArrays.get(1) == null ||
                bulkArrays.get(2) == null) {
            throw new IOException("SET expects a non-null key and value.");
        }

        switch (bulkArrays.size()) {
            case 3 -> storage.set(bulkArrays.get(1), bulkArrays.get(2));
            case 5 -> {
                try {
                    long expiresAt = Long.parseLong(bulkArrays.get(4));

                    if (expiresAt <= 0) throw new IOException("Expiry must be a positive and larger than 0.");

                    if (bulkArrays.get(3).equalsIgnoreCase("EX")) {
                        expiresAt = Math.multiplyExact(expiresAt, 1000L);
                        storage.set(bulkArrays.get(1), bulkArrays.get(2), expiresAt);
                    } 
                    else if (bulkArrays.get(3).equalsIgnoreCase("PX")) {
                        storage.set(bulkArrays.get(1), bulkArrays.get(2), expiresAt);
                    }
                    else {
                        throw new IOException("Expected EX or PX.");
                    }
                } catch (NumberFormatException | ArithmeticException e) {
                    throw new IOException("Invalid expiry duration.", e);
                }
            }
            default -> throw new IOException("Incorrect SET command format.");
        }

        return "+OK\r\n";
    }

    static public String handleGet(List<String> bulkArrays, RedisStore storage) throws IOException {
        if (bulkArrays.size() != 2 || bulkArrays.get(1) == null) {
            throw new IOException("GET expects one non-null key.");
        }

        String value = storage.get(bulkArrays.get(1));

        if (value == null) {
            return "$-1\r\n";
        }

        int byteLength = value.getBytes(StandardCharsets.UTF_8).length;

        return "$" + byteLength + NEW_LINE + value + NEW_LINE;
    }

    static public String handlePush(List<String> bulkArrays, RedisStore storage, String command) throws IOException {
        if (bulkArrays.size() < 3) {
            throw new IOException("RPUSH/LPUSH expects at least 3 arguments. RPUSH/LPUSH <list_name> <element_name>");
        }

        String key = bulkArrays.get(1);
        int resultingSize = storage.listSize(key);

        for (int i = 2; i < bulkArrays.size(); i++) {
            storage.push(key, bulkArrays.get(i), command.toUpperCase());
            resultingSize++;
        }

        return ":" + resultingSize + NEW_LINE;
    }

    static public String handlePop(List<String> bulkArrays, RedisStore storage) throws IOException {
        if (bulkArrays.size() < 2) {
            throw new IOException("LPOP expects at least 2 arguments. LPOP <list_name>");
        }

        return switch (bulkArrays.size()) {
            case 2 -> {
                String pop = storage.pop(bulkArrays.get(1));
                if (pop == null) yield "$-1\r\n";
                yield "$" + pop.length() + NEW_LINE + pop + NEW_LINE;
            }
            case 3 -> {
                int amount, arrayCount = 0;
                
                try {
                    amount = Integer.parseInt(bulkArrays.get(2));
                    if (amount > storage.listSize(bulkArrays.get(1))) 
                        amount = storage.listSize(bulkArrays.get(1));
                } catch (NumberFormatException e) {
                    throw new IOException("Value is not an integer and/or out of range.", e);
                }
                 
                String message = "";

                while (arrayCount < amount) {
                    String poppedElement = storage.pop(bulkArrays.get(1));
                    // Does LPOP accept null elements?
                    int byteLength = poppedElement.getBytes(StandardCharsets.UTF_8).length;
                    message += "$" + byteLength + NEW_LINE + poppedElement + NEW_LINE;
                    arrayCount++;
                }

                yield "*" + arrayCount + NEW_LINE + message;
            }

            default -> throw new IOException("Incorrect POP command format.");
        };
        
    }

    static public String handleBlockingPop(List<String> bulkArrays, RedisStore storage) throws IOException {
        if (bulkArrays.size() != 3) throw new IOException("Incorrect BLPOP command format");

        String key = bulkArrays.get(1);
        Duration timeout;

        try {
            double timeoutSeconds = Double.parseDouble(bulkArrays.get(2));

            if (!Double.isFinite(timeoutSeconds) || timeoutSeconds < 0) {
                throw new IOException("Invalid BLPOP timeout.");
            }

            long timeoutNanos = Math.round(timeoutSeconds * 1_000_000_000L);

            timeout = Duration.ofNanos(timeoutNanos);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid BLPOP timeout.", e);
        }

        try {
            String value = storage.blockingPop(key, timeout);

            if (value == null) {
                return "*-1\r\n";
            }

            int keyLength = key.getBytes(StandardCharsets.UTF_8).length;
            int valueLength = value.getBytes(StandardCharsets.UTF_8).length;

            return """
                   *2\r
                   $""" + keyLength + NEW_LINE + key + NEW_LINE + "$" + valueLength + NEW_LINE + value + NEW_LINE;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("BLPOP was interrupted.", e);
        } catch (ExecutionException e) {
            throw new IOException("BLPOP failed while waiting.", e);
        }
    }
    
    static public String handleRange(List<String> bulkArrays, RedisStore storage) throws IOException {
        if (bulkArrays.size() < 4) {
            throw new IOException("LRANGE expects 4 arguments. LRANGE <list_name> <start> <stop>");
        }

        int startIndex, endIndex;
        int arraySize = 0;
        ListState listToAdd = storage.getOrCreateListState(bulkArrays.get(1));
        String arrayMessage = "";
        
        try {
            startIndex = Integer.parseInt(bulkArrays.get(2));
            endIndex = Integer.parseInt(bulkArrays.get(3));

            // nested ifs, may need to be refactored
            if (startIndex < 0) {
                startIndex = startIndex + listToAdd.size();
                if (startIndex < 0) {
                    startIndex = 0;
                }
            }

            if (endIndex < 0) {
                endIndex = endIndex + listToAdd.size();
                if (endIndex < 0) {
                    endIndex = 0;
                }
            }

        } catch (NumberFormatException e) {
            throw new IOException("Value is not an integer and/or out of range.", e);
        }
            
        if (listToAdd == null || (startIndex >= listToAdd.size()) || (startIndex >= endIndex))
            return "*0\r\n";

        if (endIndex >= listToAdd.size()) {
            endIndex = listToAdd.getLastIndex();
        }

        List<String> rangeList = listToAdd.range(startIndex, endIndex);

        for (String element : rangeList) {
            int byteLength = element.getBytes(StandardCharsets.UTF_8).length;
            arrayMessage += "$" + byteLength + NEW_LINE + element + NEW_LINE;
            arraySize++;
        }

        return "*" + arraySize + NEW_LINE + arrayMessage;
    }

    static public String handleLen(List<String> bulkArrays, RedisStore storage) throws IOException {
        return ":" + storage.listSize(bulkArrays.get(1)) + NEW_LINE;
    }

    static public String handleType(List<String> bulkArrays, RedisStore storage) throws IOException {
        if (bulkArrays.size() != 2 || bulkArrays.get(1) == null) {
            throw new IOException("TYPE expects one non-null key.");
        }

        String type = storage.getType(bulkArrays.get(1));

        return "+" + type + NEW_LINE;
    }

    static public String handleXAdd(List<String> bulkArrays, RedisStore storage) throws IOException {
        if ((bulkArrays.size() - 3) % 2 != 0 || bulkArrays.size() < 5) 
            throw new IOException("XADD expects at least one key-value pair argument.");

        // Extract stream key and entry ID
        String streamKey = bulkArrays.get(1);
        String entryId = bulkArrays.get(2);

        if (streamKey == null || entryId == null) {
            throw new IOException("Stream key and ID cannot be null.");
        }

        // Collect field-value pairs
        Map<String, String> fields = new HashMap<>();

        for (int i = 3; i < bulkArrays.size(); i += 2) {
            String field = bulkArrays.get(i);
            String value = bulkArrays.get(i + 1);

            if (field == null || value == null) {
                throw new IOException("Field names and values cannot be null.");
            }

            fields.put(field, value);
        }

        // Retrieve or create stream
        RedisStream stream = storage.getStream(streamKey);

        // Append one entry containing all fields
        String newId = stream.appendEntry(entryId, fields);

        // Return the new entry ID as a RESP bulk string
        int byteLength = newId.getBytes(StandardCharsets.UTF_8).length;

        return "$" + byteLength + NEW_LINE + newId + NEW_LINE;
    }

 }