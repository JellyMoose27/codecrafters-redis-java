package server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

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

        for (int i = 2; i < bulkArrays.size(); i++) {
            storage.push(bulkArrays.get(1), bulkArrays.get(i), command.toUpperCase());
        }
        
        return ":" + storage.getList(bulkArrays.get(1)).size() + NEW_LINE;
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
                    if (amount > storage.getList(bulkArrays.get(1)).size()) 
                        amount = storage.getList(bulkArrays.get(1)).size();
                } catch (NumberFormatException e) {
                    throw new IOException("Value is not an integer and/or out of range.", e);
                }
                 
                String message = "";

                while (arrayCount < amount) {
                    String poppedElement = storage.pop(bulkArrays.get(1));
                    message += "$" + poppedElement.length() + NEW_LINE + poppedElement + NEW_LINE;
                    System.out.println(message);
                    arrayCount++;
                }

                yield "*" + arrayCount + NEW_LINE + message;
            }

            default -> throw new IOException("Incorrect POP command format.");
        };
        
    }

    static public String handleRange(List<String> bulkArrays, RedisStore storage) throws IOException {
        if (bulkArrays.size() < 4) {
            throw new IOException("LRANGE expects 4 arguments. LRANGE <list_name> <start> <stop>");
        }

        int startIndex, endIndex;
        int arraySize = 0;
        ArrayList<String> listToAdd = storage.getList(bulkArrays.get(1));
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
            endIndex = listToAdd.indexOf(listToAdd.getLast());
        }

        for (int i = startIndex; i <= endIndex; i++) {
            arrayMessage += "$" + listToAdd.get(i).length() + NEW_LINE + listToAdd.get(i) + NEW_LINE;
            arraySize++;
        }

        return "*" + arraySize + NEW_LINE + arrayMessage;
    }

    static public String handleLen(List<String> bulkArrays, RedisStore storage) throws IOException {
        ArrayList<String> listToAdd = storage.getList(bulkArrays.get(1));
        if (listToAdd == null) return ":0\r\n";
        return ":" + listToAdd.size() + NEW_LINE;
    }

 }