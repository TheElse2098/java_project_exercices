package fr.tp.inf112.projects.robotsim.app;

import fr.tp.inf112.projects.canvas.model.Canvas;

/**
 * Kafka settings shared by the simulation microservice (producer) and the simulator viewer (consumer),
 * so that both always use the same broker and the same topic names.
 */
public class SimulationServiceUtils {

	public static final String BOOTSTRAP_SERVERS = "localhost:9092";

	private static final String TOPIC = "simulation-";

	public static String getTopicName(final Canvas factoryModel) {
		return TOPIC + factoryModel.getId();
	}
}
