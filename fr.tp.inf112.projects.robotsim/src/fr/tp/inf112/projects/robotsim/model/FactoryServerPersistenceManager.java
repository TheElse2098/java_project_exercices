package fr.tp.inf112.projects.robotsim.model;

import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasChooser;
import fr.tp.inf112.projects.canvas.model.impl.AbstractCanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.server.RequestSender;
import fr.tp.inf112.projects.robotsim.server.WebServer;

import java.io.*;

public class FactoryServerPersistenceManager extends AbstractCanvasPersistenceManager {

    public FactoryServerPersistenceManager(final CanvasChooser canvasChooser) {
        super(canvasChooser);
    }

    @Override
    public Canvas read(final String canvasId) throws IOException {
        try (final RequestSender sender = new RequestSender(WebServer.PORT)) {
            sender.sendCommand(canvasId);

            final InputStream networkIS = sender.getInputStream();
            final BufferedInputStream bufInputStream = new BufferedInputStream(networkIS);
            final ObjectInputStream objectInputStream = new ObjectInputStream(bufInputStream);

            return (Canvas) objectInputStream.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException("Failed to deserialize Canvas from server", e);
        }
    }

    @Override
    public void persist(Canvas canvasModel) throws IOException {
        try (final RequestSender sender = new RequestSender(WebServer.PORT)) {
            sender.sendCommand("PERSIST");

            final OutputStream networkOutputStream = sender.getOutputStream();
            final BufferedOutputStream bufOutStream = new BufferedOutputStream(networkOutputStream);
            final ObjectOutputStream objOutStream = new ObjectOutputStream(bufOutStream);

            objOutStream.writeObject(canvasModel);
            objOutStream.flush();
        }
    }

    @Override
    public boolean delete(final Canvas canvasModel) throws IOException {
        final File canvasFile = new File(canvasModel.getId());
        return canvasFile.delete();
    }
}
