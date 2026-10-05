package fr.tp.inf112.projects.robotsim.view;

import java.awt.Component;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JOptionPane;

import fr.tp.inf112.projects.canvas.view.FileCanvasChooser;
import fr.tp.inf112.projects.robotsim.server.RequestProcessor;
import fr.tp.inf112.projects.robotsim.server.RequestSender;
import fr.tp.inf112.projects.robotsim.server.WebServer;


public class FileServerCanvasChooser extends FileCanvasChooser {

	private static final char EXTENSION_SEPARATOR_CHAR = '.';

	private final String fileExtension;

	private final int serverPort;

	public FileServerCanvasChooser(final String fileExtension,
								   final String documentTypeLabel) {
		this(null, fileExtension, documentTypeLabel, WebServer.PORT);
	}

	public FileServerCanvasChooser(final Component viewer,
								   final String fileExtension,
								   final String documentTypeLabel) {
		this(viewer, fileExtension, documentTypeLabel, WebServer.PORT);
	}

	public FileServerCanvasChooser(final Component viewer,
								   final String fileExtension,
								   final String documentTypeLabel,
								   final int serverPort) {
		super(viewer, fileExtension, documentTypeLabel);

		this.fileExtension = fileExtension;
		this.serverPort = serverPort;
	}

	@Override
	protected String browseCanvases(final boolean open)
	throws IOException {
		return open ? choseCanvasOnServer() : askForNewCanvasName();
	}

	private String choseCanvasOnServer()
	throws IOException {
		final List<String> canvasNames = fetchCanvasNamesFromServer();

		if (canvasNames.isEmpty()) {
			JOptionPane.showMessageDialog(getViewer(),
										  "No model file was found on the persistence server.",
										  "Open a model",
										  JOptionPane.INFORMATION_MESSAGE);

			return null;
		}

		return (String) JOptionPane.showInputDialog(getViewer(),
													"Chose the model to open:",
													"Open a model",
													JOptionPane.QUESTION_MESSAGE,
													null,
													canvasNames.toArray(new String[0]),
													canvasNames.get(0));
	}

	private String askForNewCanvasName() {
		final String canvasName = JOptionPane.showInputDialog(getViewer(),
				"Enter the name of the model file:",
				"Save the model",
				JOptionPane.QUESTION_MESSAGE);

		return canvasName == null || canvasName.isBlank() ? null : canvasName.trim();

	}

	private List<String> fetchCanvasNamesFromServer()
	throws IOException {
		try (final RequestSender sender = new RequestSender(serverPort)) {
			sender.sendCommand(RequestProcessor.LIST_COMMAND);

			final ObjectInputStream objectInputStream =
					new ObjectInputStream(new BufferedInputStream(sender.getInputStream()));
			final String[] fileNames = (String[]) objectInputStream.readObject();

			final List<String> canvasNames = new ArrayList<>();

			if (fileNames != null) {
				for (final String fileName : fileNames) {
					if (fileName.endsWith(EXTENSION_SEPARATOR_CHAR + fileExtension)) {
						canvasNames.add(fileName);
					}
				}
			}

			Collections.sort(canvasNames);

			return canvasNames;
		}
		catch (ClassNotFoundException ex) {
			throw new IOException("Failed to read the model file names sent by the server", ex);
		}
	}
}
