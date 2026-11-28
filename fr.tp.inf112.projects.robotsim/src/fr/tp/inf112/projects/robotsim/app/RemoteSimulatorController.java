package fr.tp.inf112.projects.robotsim.app;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.model.Component;
import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.canvas.model.impl.BasicPoint;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

public class RemoteSimulatorController extends SimulatorController {

    private static final Logger LOGGER = Logger.getLogger(RemoteSimulatorController.class.getName());

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private final ObjectMapper objectMapper = new ObjectMapper();

    private volatile boolean animationRunning;

    public RemoteSimulatorController(final Factory factoryModel,
                                     final CanvasPersistenceManager persistenceManager) {
        super(factoryModel, persistenceManager);

        final PolymorphicTypeValidator typeValidator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType(PositionedShape.class.getPackageName())
                .allowIfSubType(Component.class.getPackageName())
                .allowIfSubType(BasicPoint.class.getPackageName())
                .allowIfSubType(ArrayList.class.getName())
                .allowIfSubType(LinkedHashSet.class.getName())
                .allowIfSubType(CopyOnWriteArrayList.class.getName())
                .build();

        objectMapper.activateDefaultTyping(typeValidator, ObjectMapper.DefaultTyping.NON_FINAL);
    }


    @Override
    public void startAnimation() {
        if ("true".equals(callService("/start"))) {
            animationRunning = true;
            new Thread(() -> new FactorySimulationEventConsumer(this).consumeMessages(),
                       "Simulation event consumer").start();
        }
    }

    @Override
    public void stopAnimation() {
        animationRunning = false;
        callService("/stop");
        ((Factory) getCanvas()).stopSimulation(); // local copy: just sets the flag so the loop and the viewer stop
    }

    @Override
    public boolean isAnimationRunning() {
        return animationRunning;
    }

    public void setCanvas(final String factoryJson) {
        try {
            setCanvas(objectMapper.readValue(factoryJson, Factory.class));
        } catch (JsonProcessingException e) {
            LOGGER.severe("Could not parse the factory received from Kafka: " + e);
        }
    }

    @Override
    public void setCanvas(final Canvas canvasModel) {
        // the new factory reuses the old one's notifier, which holds the viewer as observer
        if (getCanvas() != null) {
            ((Factory) canvasModel).setNotifier(((Factory) getCanvas()).getNotifier());
        }
        super.setCanvas(canvasModel);
        ((Factory) getCanvas()).notifyObservers();
    }


    private String callService(final String path) {
        try {
            // URI(scheme, userInfo, host, port, path, query, fragment) encodes the characters not allowed in URLs
            final URI uri = new URI("http", null, "localhost", 8080, path, "id=" + getCanvas().getId(), null);
            final HttpRequest request = HttpRequest.newBuilder().uri(uri).GET().build();
            final HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            LOGGER.fine(path + " -> " + response.body());
            return response.body();
        } catch (IOException | URISyntaxException e) {
            LOGGER.severe("Call to " + path + " failed: " + e);
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }
}