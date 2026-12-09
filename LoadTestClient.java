import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Load test: starts N clients at the same time.
 * Each client sends M lines to the server and reads the echoes.
 * Usage: java LoadTestClient [host] [port] [N] [M]
 */
public class LoadTestClient {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;
    private static final int DEFAULT_CLIENTS = 50;
    private static final int DEFAULT_LINES = 1000;

    /** One client: connects, sends M lines, then closes. */
    private static class ClientTask implements Runnable {

        private final String host;
        private final int port;
        private final int lines;
        private final int id;

        ClientTask(String host, int port, int lines, int id) {
            this.host = host;
            this.port = port;
            this.lines = lines;
            this.id = id;
        }

        @Override
        public void run() {
            try (Socket socket = new Socket(host, port)) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(
                        socket.getInputStream(), StandardCharsets.ISO_8859_1));
                PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                        socket.getOutputStream(), StandardCharsets.ISO_8859_1), true);

                // Read the welcome message
                reader.readLine();

                // Send the lines and read each echo
                for (int i = 1; i <= lines; i++) {
                    writer.println("Client " + id + " line " + i);
                    reader.readLine();
                }
            } catch (IOException e) {
                System.err.println("Test client " + id + " error: " + e.getMessage());
            }
        }
    }

    /** Starts N threads and waits for all of them. */
    public static void main(String[] args) throws InterruptedException {
        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;
        int clients = DEFAULT_CLIENTS;
        int lines = DEFAULT_LINES;

        if (args.length > 0) {
            host = args[0];
        }
        if (args.length > 1) {
            port = Integer.parseInt(args[1]);
        }
        if (args.length > 2) {
            clients = Integer.parseInt(args[2]);
        }
        if (args.length > 3) {
            lines = Integer.parseInt(args[3]);
        }

        Thread[] threads = new Thread[clients];
        long start = System.currentTimeMillis();

        for (int i = 0; i < clients; i++) {
            threads[i] = new Thread(new ClientTask(host, port, lines, i + 1));
            threads[i].start();
        }

        // Wait until every client has finished
        for (int i = 0; i < clients; i++) {
            threads[i].join();
        }

        long duration = System.currentTimeMillis() - start;
        System.out.println("Done: " + clients + " clients x " + lines
                + " lines = " + (clients * lines) + " lines expected.");
        System.out.println("Duration: " + duration + " ms");
    }
}