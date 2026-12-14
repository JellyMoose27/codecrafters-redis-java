import server.RedisServer;

public class Main {
  public static void main(String[] args){
    // You can use print statements as follows for debugging, they'll be visible when running tests.
    System.out.println("Logs from your program will appear here!");
    int port = 6379;
    new RedisServer(port, "0.0.0.0").start();
  }
}
