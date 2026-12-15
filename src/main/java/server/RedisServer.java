package server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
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
        try (clientSocket; clientSocket) {
            byte[] buffer = new byte[1024];
            int bytesToRead;

            /*
            wrap the read() in a loop to keep reading until client disconnects
            client is disconnected when read returns -1
            */ 
            while ((bytesToRead = clientSocket.getInputStream().read(buffer)) != -1) {
                String command = new String(buffer, 0, bytesToRead);
                
                for (byte b : buffer) {
                    System.out.println("Byte in the buffer is " + b);
                }

                // split the message into an array of readable commands for easier parsing
                String[] commandArray = command.split(NEW_LINE);

                switch (commandArray[2].toUpperCase()) {
                    case "PING" -> {
                        clientSocket.getOutputStream().write("+PONG\r\n".getBytes());
                        clientSocket.getOutputStream().flush();
                    }
                    case "ECHO" -> {
                        String output = "$" + commandArray[4].length() + NEW_LINE + commandArray[4] + NEW_LINE;
                        clientSocket.getOutputStream().write(output.getBytes());
                        clientSocket.getOutputStream().flush();
                    }
                    default -> throw new IllegalStateException("Unexpected value: " + commandArray[2].toUpperCase());
                }
            }

        } catch (IOException e) {
            System.out.println("IOException Client: " + e.getMessage());
        }
        
    }
}