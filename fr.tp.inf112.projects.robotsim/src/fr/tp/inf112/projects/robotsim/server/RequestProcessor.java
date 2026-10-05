package fr.tp.inf112.projects.robotsim.server;

import fr.tp.inf112.projects.canvas.model.Canvas;
import java.io.*;
import java.net.Socket;

public class RequestProcessor implements Runnable {

    /**
     * Command asking for the names of the model files stored by the server. Any other command that
     * is not PERSIST is understood as the identifier of a model to be read.
     */
    public static final String LIST_COMMAND = "LIST";

    private final Socket socket;

    public RequestProcessor(Socket socket) {
        this.socket = socket;
    }

    /**
     * Reads the command line byte per byte directly from the raw stream.
     * A BufferedReader cannot be used here: it would read ahead and swallow the
     * beginning of the serialized Canvas that follows the PERSIST command.
     *
     * @return the command without its line terminator, or null if the client closed.
     */
    private String readCommandLine(final InputStream inputStream) throws IOException {
        final ByteArrayOutputStream lineBytes = new ByteArrayOutputStream();
        int readByte;

        while ((readByte = inputStream.read()) != -1) {
            if (readByte == '\n') {
                break;
            }
            if (readByte != '\r') {
                lineBytes.write(readByte);
            }
        }

        if (readByte == -1 && lineBytes.size() == 0) {
            return null;
        }

        return lineBytes.toString("UTF-8");
    }

    @Override
    public void run() {
        try (Socket clientSocket = socket) {
            final InputStream socketInputStream = clientSocket.getInputStream();

            String commande = readCommandLine(socketInputStream);
            if (commande == null) return;

            System.out.println("Command received: " + commande);

            if ("PERSIST".equals(commande)) {
                BufferedInputStream bis = new BufferedInputStream(socketInputStream);
                ObjectInputStream objIn = new ObjectInputStream(bis);

                Canvas canvasRecu = (Canvas) objIn.readObject();

                try (ObjectOutputStream fileOut = new ObjectOutputStream(new FileOutputStream(canvasRecu.getId()))) {
                    fileOut.writeObject(canvasRecu);
                }
                System.out.println("Canvas '" + canvasRecu.getId() + "' successfully persisted on server.");

            } else if (LIST_COMMAND.equals(commande)) {
                final File workingDirectory = new File(System.getProperty("user.dir"));
                final String[] fileNames = workingDirectory.list((directory, name) -> new File(directory, name).isFile());

                BufferedOutputStream bos = new BufferedOutputStream(clientSocket.getOutputStream());
                ObjectOutputStream objOut = new ObjectOutputStream(bos);

                objOut.writeObject(fileNames == null ? new String[0] : fileNames);
                objOut.flush();

                System.out.println("Sent " + (fileNames == null ? 0 : fileNames.length) + " file name(s) to the client.");

            } else {
                String canvasId = commande;
                File fichier = new File(canvasId);

                BufferedOutputStream bos = new BufferedOutputStream(clientSocket.getOutputStream());
                ObjectOutputStream objOut = new ObjectOutputStream(bos);

                if (fichier.exists()) {
                    try (ObjectInputStream fileIn = new ObjectInputStream(new FileInputStream(fichier))) {
                        Canvas canvasCharge = (Canvas) fileIn.readObject();
                        objOut.writeObject(canvasCharge);
                    }
                } else {
                    objOut.writeObject(null);
                }
                objOut.flush();
            }

            System.out.println("Client " + clientSocket.getRemoteSocketAddress() + " disconnected cleanly.");
        }
        catch (IOException | ClassNotFoundException ex) {
            System.err.println("Error while processing request: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}
