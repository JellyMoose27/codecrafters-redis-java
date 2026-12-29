package server;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeoutException;

public class RedisServer {
    private final int port;
    private final String hostname;
    private final RedisStore storage;

    public RedisServer(int port, String hostname) {
        this.port = port;
        this.hostname = hostname;
        this.storage = new RedisStore();
    }

    public void start() throws TimeoutException {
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
                    try {
                        handleClient(clientSocket);
                    } catch (TimeoutException ex) {
                        System.getLogger(RedisServer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
                    }
                });
            }

        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    public String handleCommand(List<String> bulkArrays) throws IOException, TimeoutException {
        if (bulkArrays == null || bulkArrays.isEmpty() || bulkArrays.getFirst() == null) {
            throw new IOException("Invalid command.");
        }

        String command = bulkArrays.getFirst();

        return switch (command.toUpperCase()) {
            case "PING" -> {
                yield commandHandler.handlePing(bulkArrays);
            }

            case "ECHO" -> {
                yield commandHandler.handleEcho(bulkArrays);
            }
            
            case "SET" -> {
                yield commandHandler.handleSet(bulkArrays, storage);
            }

            case "GET" -> {
                yield commandHandler.handleGet(bulkArrays, storage);
            }

            case "RPUSH", "LPUSH" -> {
                yield commandHandler.handlePush(bulkArrays, storage, command);
            }

            case "LPOP" -> {
                yield commandHandler.handlePop(bulkArrays, storage);
            }

            case "BLPOP" -> {
                yield commandHandler.handleBlockingPop(bulkArrays, storage);
            }

            case "LRANGE" -> {
                yield commandHandler.handleRange(bulkArrays, storage);
            }

            case "LLEN" -> {
                yield commandHandler.handleLen(bulkArrays, storage);
            }

            default -> {
                throw new IOException("Unknown command: " + command);
            }
        };
    }

    public void handleClient(Socket clientSocket) throws TimeoutException {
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