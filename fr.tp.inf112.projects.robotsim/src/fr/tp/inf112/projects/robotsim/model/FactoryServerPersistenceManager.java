package fr.tp.inf112.projects.robotsim.model;

import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasChooser;
import fr.tp.inf112.projects.canvas.model.impl.AbstractCanvasPersistenceManager;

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
        try (
                final InputStream fileInputStream = new FileInputStream(canvasId);
                final InputStream bufInputStream = new BufferedInputStream(fileInputStream);
                final ObjectInputStream objectInputStrteam = new ObjectInputStream(bufInputStream);
        ) {
            return (Canvas) objectInputStrteam.readObject();
        }
        catch (ClassNotFoundException | IOException ex) {
            throw new IOException(ex);
        }

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void persist(Canvas canvasModel)
            throws IOException {
        try (
                final OutputStream fileOutStream = new FileOutputStream(canvasModel.getId());
                final OutputStream bufOutStream = new BufferedOutputStream(fileOutStream);
                final ObjectOutputStream objOutStream = new ObjectOutputStream(bufOutStream);
        ) {
            objOutStream.writeObject(canvasModel);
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

}
