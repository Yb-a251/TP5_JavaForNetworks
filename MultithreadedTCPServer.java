import java.io.*;
import java.net.*;
import java.util.concurrent.atomic.AtomicInteger;

/** TCP server that handles multiple clients concurrently. */
public class MultithreadedTCPServer {

    private static final int DEFAULT_PORT = 8080;
    private final int port;
    private int nextClientId = 0;

    // Shared counters used by all client threads (thread-safe)
    public static final AtomicInteger activeClients = new AtomicInteger(0);
    public static final AtomicInteger totalMessages = new AtomicInteger(0);

    /** Creates a server with the given port. */
    public MultithreadedTCPServer(int port) {
        this.port = port;
    }

    /** Creates a server with the default port. */
    public MultithreadedTCPServer() {
        this(DEFAULT_PORT);
    }

    /** Accepts connections and starts one thread per client. */
    public void launch() {

        System.out.println(this);

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            System.out.println("Server started on port " + port);

            while (true) {

                Socket clientSocket = serverSocket.accept();

                // Assign a unique ID to the client
                int clientId = ++nextClientId;

                // Start a separate thread for each client
                ConnectionThread thread =
                        new ConnectionThread(clientSocket, clientId);

                thread.start();

                System.out.println("Active threads: "
                        + Thread.activeCount());
            }

        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    /** Returns the server information. */
    @Override
    public String toString() {
        return "Multithreaded TCP Server - Port: " + port;
    }

    /** Starts the server with the selected port. */
    public static void main(String[] args) {

        MultithreadedTCPServer server;

        if (args.length > 0) {
            server = new MultithreadedTCPServer(
                    Integer.parseInt(args[0]));
        } else {
            server = new MultithreadedTCPServer();
        }

        server.launch();
    }
}