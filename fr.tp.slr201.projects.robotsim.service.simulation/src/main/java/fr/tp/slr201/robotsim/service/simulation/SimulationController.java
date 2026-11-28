package fr.tp.slr201.robotsim.service.simulation;

import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.FactoryModelChangedNotifier;
import fr.tp.inf112.projects.robotsim.model.FactoryServerPersistenceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class SimulationController {

    private static final Logger LOGGER = LoggerFactory.getLogger(SimulationController.class);

    // b. factories currently being simulated, by ID (thread-safe: several requests can arrive at once)
    private final Map<String, Factory> simulatedFactories = new ConcurrentHashMap<>();

    @Autowired
    private KafkaTemplate<String, Factory> simulationEventTemplate;

    @GetMapping("/start")
    public boolean startSimulation(@RequestParam String id) {
        try {
            // a. read the factory from the persistence server
            final Factory factory = (Factory) new FactoryServerPersistenceManager(null).read(id);
            if (factory == null) {
                LOGGER.warn("Factory '{}' not found on the persistence server", id);
                return false;
            }
            simulatedFactories.put(id, factory);
            final FactoryModelChangedNotifier notifier =
                    new KafkaFactoryModelChangeNotifier(factory, simulationEventTemplate);
            factory.setNotifier(notifier);
            // c. start it
            factory.startSimulation();
            LOGGER.info("Started simulation of '{}'", id);
            return true;
        } catch (IOException e) {
            LOGGER.error("Could not read factory '{}'", id, e);
            return false;
        }
    }

    @GetMapping("/factory")
    public Factory getFactory(@RequestParam String id) {
        LOGGER.info("Sending factory '{}'", id);
        return simulatedFactories.get(id);
    }

    @GetMapping("/stop")
    public boolean stopSimulation(@RequestParam String id) {
        final Factory factory = simulatedFactories.remove(id);
        if (factory == null) {
            LOGGER.warn("Factory '{}' is not being simulated", id);
            return false;
        }
        factory.stopSimulation();
        LOGGER.info("Stopped simulation of '{}'", id);
        return true;
    }
}