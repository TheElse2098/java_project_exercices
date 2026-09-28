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

        this.writer = new PrintWriter(socket.getOutputStream(), true);
        // No BufferedReader here on purpose: it would buffer (and swallow) the bytes
        // of the binary answer that an ObjectInputStream has to read afterwards.
    }

    /**
     * Sends a command line without waiting for any textual answer. To be used
     * whenever the server replies with a serialized object instead of a line.
     */
    public void sendCommand(String input) {
        writer.println(input);
    }

    /**
     * Sends a command line and waits for a single line of text in return.
     * Must NOT be used on a connection whose answer is then read as an object:
     * the reader created here buffers the raw bytes of that answer.
     */
    public String sendMessage(String input) throws IOException {
        if (reader == null) {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        }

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
