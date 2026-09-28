package fr.tp.inf112.projects.robotsim.server;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;

public class RequestSender implements AutoCloseable{
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    public RequestSender(int port) throws IOException {
        // A client CREATES a socket and connects; only the server uses a ServerSocket.
        this.socket = new Socket();

        socket.connect(new InetSocketAddress("localhost", port), 1000);
        System.out.println("Connected to " + socket.getRemoteSocketAddress());

        this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.writer = new PrintWriter(socket.getOutputStream(), true);

    }

    public String sendMessage(String input) throws IOException {
        writer.println(input);
        return reader.readLine();
    }

    public InputStream getInputStream() throws IOException {
        return this.socket.getInputStream();
    }
    public OutputStream getOutputStream() throws IOException {
        return this.socket.getOutputStream();
    }

    public void close() throws IOException {
        if (reader != null) reader.close();
        if (writer != null) writer.close();
        if (socket != null) socket.close();
        System.out.println("Connection closed.");
    }


}
