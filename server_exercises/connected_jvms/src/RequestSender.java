import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

public class RequestSender {

    public static void main(String[] args) throws IOException {
        // A client CREATES a socket and connects; only the server uses a ServerSocket.
        try (Socket socket = new Socket();
             BufferedReader console = new BufferedReader(new InputStreamReader(System.in))) {

            socket.connect(new InetSocketAddress("localhost", WebServer.PORT), 1000);
            System.out.println("Connected to " + socket.getRemoteSocketAddress() + ". Type a message ('quit' to exit).");

            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);

            String line;
            while ((line = console.readLine()) != null && !"quit".equals(line)) {
                writer.println(line);
                System.out.println(reader.readLine());
            }
        }
    }
}
