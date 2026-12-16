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

public class RedisServer {
    private final int port;
    private final String hostname;
    private final String NEW_LINE = "\r\n";

    public RedisServer(int port, String hostname) {
        this.port = port;
        this.hostname = hostname;
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket();) {
            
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
            ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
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

    public void handleClient(Socket clientSocket) {
        // initialize buffer and bytesToRead to read input from the client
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
                    // Ignore or handle as a protocol error for now.
                    continue;
                }

                if (bulkArrays.isEmpty() || bulkArrays.getFirst() == null) {
                    throw new IOException("Invalid command.");
                }

                String command = bulkArrays.getFirst();

                switch (command.toUpperCase()) {
                    case "PING" -> {
                        if (bulkArrays.size() != 1) {
                            throw new IOException("PING expects no arguments.");
                        }

                        output.write("+PONG\r\n".getBytes(StandardCharsets.US_ASCII));
                    }

                    case "ECHO" -> {
                        if (bulkArrays.size() != 2 || bulkArrays.get(1) == null) {
                            throw new IOException("ECHO expects one non-null argument.");
                        }

                        byte[] payload = bulkArrays.get(1).getBytes(StandardCharsets.UTF_8);

                        String header = "$" + payload.length + NEW_LINE;
                        output.write(header.getBytes(StandardCharsets.US_ASCII));
                        output.write(payload);
                        output.write("\r\n".getBytes(StandardCharsets.US_ASCII));
                    }

                    default -> {
                        throw new IOException("Unknown command: " + command);
                    }
                }

                output.flush();
            }

        } catch (IOException e) {
            System.out.println("IOException Client: " + e.getMessage());
        }
    }
}