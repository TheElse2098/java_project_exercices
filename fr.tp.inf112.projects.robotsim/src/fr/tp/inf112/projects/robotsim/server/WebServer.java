package fr.tp.inf112.projects.robotsim.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class WebServer {

    public static final int PORT = 80;

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server listening on port " + PORT + "...");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("Connection from " + socket.getRemoteSocketAddress());
                new Thread(new RequestProcessor(socket)).start();
            }
        }
        catch (IOException ex) {
            System.err.println("Server stopped: " + ex.getMessage());
        }
    }
}
