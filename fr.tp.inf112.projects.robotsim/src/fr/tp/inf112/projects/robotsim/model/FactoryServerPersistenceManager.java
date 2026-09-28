package fr.tp.inf112.projects.robotsim.model;

import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasChooser;
import fr.tp.inf112.projects.canvas.model.impl.AbstractCanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.server.RequestSender;

import java.io.*;

public class FactoryServerPersistenceManager extends AbstractCanvasPersistenceManager {

    public FactoryServerPersistenceManager(final CanvasChooser canvasChooser) {

        super(canvasChooser);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Canvas read(final String canvasId)
            throws IOException {

        try (final RequestSender sender = new RequestSender(80);) {
            sender.sendMessage(canvasId);

            try (
                    final InputStream networkIS = sender.getInputStream();
                    final InputStream bufInputStream = new BufferedInputStream(networkIS);
                    final ObjectInputStream objectInputStream = new ObjectInputStream(bufInputStream);
            ) {
                return (Canvas) objectInputStream.readObject();
            } catch (ClassNotFoundException | IOException ex) {
                throw new IOException(ex);
            }
        }

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void persist(Canvas canvasModel) throws IOException {

        try (
                final RequestSender sender = new RequestSender(80);
        ) {
            sender.sendMessage("PERSIST");

            try (
                    final OutputStream networkOutputStream = sender.getOutputStream();
                    final OutputStream bufOutStream = new BufferedOutputStream(networkOutputStream);
                    final ObjectOutputStream objOutStream = new ObjectOutputStream(bufOutStream);
            ) {
                objOutStream.writeObject(canvasModel);
                objOutStream.flush();
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean delete(final Canvas canvasModel)
            throws IOException {
        final File canvasFile = new File(canvasModel.getId());

        return canvasFile.delete();
    }
}

