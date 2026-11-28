package fr.tp.slr201.robotsim.service.simulation;

import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.robotsim.app.SimulationServiceUtils;
import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.FactoryModelChangedNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes the whole factory to its Kafka topic each time the model changes, instead of notifying
 * local observers: the viewers are on other machines and read the topic.
 */
public class KafkaFactoryModelChangeNotifier implements FactoryModelChangedNotifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaFactoryModelChangeNotifier.class);

    private final Factory factoryModel;

    private final KafkaTemplate<String, Factory> simulationEventTemplate;

    private final String topicName;

    public KafkaFactoryModelChangeNotifier(final Factory factoryModel,
                                           final KafkaTemplate<String, Factory> simulationEventTemplate) {
        this.factoryModel = factoryModel;
        this.simulationEventTemplate = simulationEventTemplate;
        this.topicName = SimulationServiceUtils.getTopicName(factoryModel);

        // Only describes the topic; the broker actually creates it on the first message it receives
        // (auto.create.topics.enable is true by default)
        TopicBuilder.name(topicName).build();
    }

    @Override
    public void notifyObservers() {
        final Message<Factory> factoryMessage = MessageBuilder.withPayload(factoryModel)
                .setHeader(KafkaHeaders.TOPIC, topicName)
                .build();

        final CompletableFuture<SendResult<String, Factory>> sendResult = simulationEventTemplate.send(factoryMessage);
        sendResult.whenComplete((result, ex) -> {
            if (ex != null) {
                // runs on a Kafka thread: an exception thrown here would be lost, so log it
                LOGGER.error("Could not publish factory '{}' to topic '{}'", factoryModel.getId(), topicName, ex);
            }
        });
    }

    // Remote viewers subscribe to the Kafka topic, they never register here
    @Override
    public boolean addObserver(final Observer observer) {
        return false;
    }

    @Override
    public boolean removeObserver(final Observer observer) {
        return false;
    }
}
