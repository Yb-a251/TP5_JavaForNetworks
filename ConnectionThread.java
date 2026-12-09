import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/** Handles communication with a single TCP client. */
public class ConnectionThread extends Thread {

    private final Socket clientSocket;
    private final int clientId;

    private BufferedReader reader;
    private PrintWriter writer;

    /** Initializes the client connection and its thread name. */
    public ConnectionThread(Socket clientSocket, int clientId) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;

        setName("ClientHandler-" + clientId);
    }

    /** Receives and echoes messages from the client. */
    @Override
    public void run() {

        // Increment the number of active clients
        MultithreadedTCPServer.activeClients.incrementAndGet();

        String clientIP = clientSocket.getInetAddress().getHostAddress();

        System.out.println(LocalDateTime.now() + " - Client "
                + clientId + " connected: " + clientIP);

        try {

            // Initialize communication streams
            reader = new BufferedReader(new InputStreamReader(
                    clientSocket.getInputStream(),
                    StandardCharsets.ISO_8859_1));

            writer = new PrintWriter(new OutputStreamWriter(
                    clientSocket.getOutputStream(),
                    StandardCharsets.ISO_8859_1), true);

            writer.println("Welcome! Your client ID is " + clientId);

            String message = reader.readLine();

            while (message != null) {

                // Count every received line
                MultithreadedTCPServer.totalMessages.incrementAndGet();

                if (message.equals("quit")) {
                    break;
                }

                System.out.println("Client " + clientId + ": " + message);

                writer.println(clientIP + ": " + message);

                message = reader.readLine();
            }

        } catch (IOException e) {
            System.err.println("Client " + clientId
                    + " error: " + e.getMessage());

        } finally {
            cleanup();
        }
    }

    /** Closes the connection and updates the shared counters. */
    private void cleanup() {

        if (writer != null) {
            writer.close();
        }

        try {
            if (reader != null) {
                reader.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing reader.");
        }

        try {
            clientSocket.close();
        } catch (IOException e) {
            System.err.println("Error closing socket.");
        }

        // Decrement the number of active clients
        MultithreadedTCPServer.activeClients.decrementAndGet();

        System.out.println(LocalDateTime.now() + " - Client "
                + clientId + " disconnected.");

        System.out.println("Remaining threads: "
                + (Thread.activeCount() - 1));

        System.out.println("Active clients: "
                + MultithreadedTCPServer.activeClients.get());

        System.out.println("Total messages: "
                + MultithreadedTCPServer.totalMessages.get());
    }
}