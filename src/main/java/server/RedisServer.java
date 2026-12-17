package server;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RedisServer {
    private final int port;
    private final String hostname;
    private final String NEW_LINE = "\r\n";
    private final RedisStore storage;

    public RedisServer(int port, String hostname) {
        this.port = port;
        this.hostname = hostname;
        this.storage = new RedisStore();
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(); 
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            
            // Since the tester restarts your program quite often, setting SO_REUSEADDR
            // ensures that we don't run into 'Address already in use' errors
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress(this.hostname, this.port));
            
            /*
            newFixedThreadPool: Creates a maximum of 10 worker threads to handle client tasks 
            Tasks are handled by resusing this amount of threads, if all threads
            are occupied then new tasks are placed in a queue until one of them becomes
            available.

            The threads pool will exist until shutdown() is called, which shuts down all thread

            newVirtualThreadPerTaskExecutor() -> Create a virutal thread for every task submitted
            */ 
            while (true) {
                // Wait for connection from client.
                Socket clientSocket = serverSocket.accept();
                
                /*
                Thread(Runnable object)
                Thread clientThread = new Thread(() 

                Runnable has a run method, which is defined by the lambda function within
                the Thread constructor.

                Runnable is an interface that represents a task that can be executed when
                a thread is created. While run() is the instructions to execute that task.
                */
                // Use ExecutorService for learning purposes
                // submit(Runnable task) -> submits a Runnable task for execution
                executor.submit(() -> {
                    handleClient(clientSocket);
                });
            }

        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    public String handleCommand(List<String> bulkArrays) throws IOException {
        if (bulkArrays == null || bulkArrays.isEmpty() || bulkArrays.getFirst() == null) {
            throw new IOException("Invalid command.");
        }

        String command = bulkArrays.getFirst();

        return switch (command.toUpperCase()) {
            case "PING" -> {
                if (bulkArrays.size() != 1) {
                    throw new IOException("PING expects no arguments.");
                }

                yield "+PONG\r\n";
            }

            case "ECHO" -> {
                if (bulkArrays.size() != 2 || bulkArrays.get(1) == null) {
                    throw new IOException("ECHO expects one non-null argument.");
                }

                String message = bulkArrays.get(1);
                int byteLength = message.getBytes(StandardCharsets.UTF_8).length;

                yield "$" + byteLength + NEW_LINE + message + NEW_LINE;
            }
            
            case "SET" -> {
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

                yield "+OK\r\n";
            }

            case "GET" -> {
                if (bulkArrays.size() != 2 || bulkArrays.get(1) == null) {
                    throw new IOException("GET expects one non-null key.");
                }

                String value = storage.get(bulkArrays.get(1));

                if (value == null) {
                    yield "$-1\r\n";
                }

                int byteLength = value.getBytes(StandardCharsets.UTF_8).length;

                yield "$" + byteLength + NEW_LINE + value + NEW_LINE;
            }

            case "RPUSH", "LPUSH" -> {
                if (bulkArrays.size() < 3) {
                    throw new IOException("RPUSH/LPUSH expects at least 3 arguments. RPUSH/LPUSH <list_name> <element_name>");
                }

                for (int i = 2; i < bulkArrays.size(); i++) {
                    storage.push(bulkArrays.get(1), bulkArrays.get(i), command.toUpperCase());
                }
                
                yield ":" + storage.getList(bulkArrays.get(1)).size() + NEW_LINE;
            }

            case "LPOP" -> {
                if (bulkArrays.size() < 2) {
                    throw new IOException("LPOP expects at least 2 arguments. LPOP <list_name>");
                }
                String pop = storage.pop(bulkArrays.get(1));
                if (pop == null) yield "$-1\r\n";
                yield "$" + pop.length() + NEW_LINE + pop + NEW_LINE;
            }

            case "LRANGE" -> {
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
                    yield "*0\r\n";

                if (endIndex >= listToAdd.size()) {
                    endIndex = listToAdd.indexOf(listToAdd.getLast());
                }

                for (int i = startIndex; i <= endIndex; i++) {
                    arrayMessage += "$" + listToAdd.get(i).length() + NEW_LINE + listToAdd.get(i) + NEW_LINE;
                    arraySize++;
                }

                yield "*" + arraySize + NEW_LINE + arrayMessage;
            }

            case "LLEN" -> {
                ArrayList<String> listToAdd = storage.getList(bulkArrays.get(1));
                if (listToAdd == null) yield ":0\r\n";
                yield ":" + listToAdd.size() + NEW_LINE;
            }

            default -> {
                throw new IOException("Unknown command: " + command);
            }
        };
    }

    public void handleClient(Socket clientSocket) {
        try (clientSocket) {
            InputStream input = clientSocket.getInputStream();
            OutputStream output = clientSocket.getOutputStream();

            /*
            wrap the read() in a loop to keep reading until client disconnects
            client is disconnected when read returns -1
            */ 
            RespParser parser = new RespParser(input);
            List<String> bulkArrays;
            while (true) {
                try {
                    bulkArrays = parser.readArray();
                } catch (EOFException e) {
                    // The input stream ended.
                    break;
                }

                // A null array is a valid RESP value, not necessarily EOF.
                if (bulkArrays == null) {
                    throw new IOException("Expected a command array, received null.");
                }

                output.write(handleCommand(bulkArrays).getBytes(StandardCharsets.UTF_8));
                output.flush();
            }

        } catch (IOException e) {
            System.out.println("IOException Client: " + e.getMessage());
        }
    }
}