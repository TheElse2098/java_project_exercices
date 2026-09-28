package fr.tp.inf112.projects.robotsim.server;

import fr.tp.inf112.projects.canvas.model.Canvas;

import java.io.*;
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

                BufferedReader clientReader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

                String commande = clientReader.readLine();

                if ("PERSIST".equals(commande)) {

                    try (ObjectInputStream objIn = new ObjectInputStream(new BufferedInputStream(clientSocket.getInputStream()))) {
                        Canvas canvasRecu = (Canvas) objIn.readObject();

                        try (ObjectOutputStream fileOut = new ObjectOutputStream(new FileOutputStream(canvasRecu.getId()))) {
                            fileOut.writeObject(canvasRecu);
                        }
                        System.out.println("Canvas sauvegardé avec succès par le serveur !");
                    } catch (ClassNotFoundException e) {
                        e.printStackTrace();
                    }
                } else {
                    String canvasId = commande;

                    File fichier = new File(canvasId);
                    try (ObjectOutputStream objOut = new ObjectOutputStream(new BufferedOutputStream(clientSocket.getOutputStream()))) {
                        if (fichier.exists()) {
                            try (ObjectInputStream fileIn = new ObjectInputStream(new FileInputStream(fichier))) {
                                Canvas canvasCharge = (Canvas) fileIn.readObject();
                                objOut.writeObject(canvasCharge);
                            }
                        } else {
                            objOut.writeObject(null);
                        }
                        objOut.flush();
                    } catch (ClassNotFoundException e) {
                        e.printStackTrace();
                    }
                }
            }

            System.out.println("Client " + clientSocket.getRemoteSocketAddress() + " disconnected");
        }
        catch (IOException ex) {
            System.err.println("Error while processing request: " + ex.getMessage());
        }
    }
}
