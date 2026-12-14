import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.lang.Thread;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class Main {
  public static void main(String[] args){
    // You can use print statements as follows for debugging, they'll be visible when running tests.
    System.out.println("Logs from your program will appear here!");

    //  Uncomment the code below to pass the first stage
    ServerSocket serverSocket = null;
    // Socket clientSocket = null;
    int port = 6379;
    try {
      serverSocket = new ServerSocket(port);
      // Since the tester restarts your program quite often, setting SO_REUSEADDR
      // ensures that we don't run into 'Address already in use' errors
      serverSocket.setReuseAddress(true);
      
      /*
      Creates a maximum of 10 worker threads to handle client tasks 
      Tasks are handled by resusing this amount of threads, if all threads
      are occupied then new tasks are placed in a queue until one of them becomes
      available.

      The threads pool will exist until shutdown() is called, which shuts down all thread
      */ 
      ExecutorService executor = Executors.newFixedThreadPool(10);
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
            // initialize buffer and bytesToRead to read input from the client
            byte[] buffer = new byte[1024];
            int bytesToRead;

            /*
            wrap the read() in a loop to keep reading until client disconnects
            client is disconnected when read returns -1
            */ 
            while ((bytesToRead = clientSocket.getInputStream().read(buffer)) != -1) {
              clientSocket.getOutputStream().write("+PONG\r\n".getBytes());
            }

            clientSocket.close();
          } catch (IOException e) {
            e.printStackTrace();
          }
        });
        
        // clientThread.start();
      }

    } catch (IOException e) {
      System.out.println("IOException: " + e.getMessage());
    } finally {
      // try {
      //   if (clientSocket != null) {
      //     clientSocket.close();
      //   }
      // } catch (IOException e) {
      //   System.out.println("IOException: " + e.getMessage());
      // }
    }
  }
}
