import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class RequestProcessor implements Runnable {

    private final Socket socket;

    public RequestProcessor(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (Socket clientSocket = socket;
             BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
             PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true)) {

            String request;
            while ((request = reader.readLine()) != null) {
                System.out.println("Received: " + request);
                writer.println("pong (I received \"" + request + "\")");
            }

            System.out.println("Client " + clientSocket.getRemoteSocketAddress() + " disconnected");
        }
        catch (IOException ex) {
            System.err.println("Error while processing request: " + ex.getMessage());
        }
    }
}
