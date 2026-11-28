package fr.tp.inf112.projects.robotsim.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import fr.tp.inf112.projects.canvas.controller.Observable;
import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.Figure;
import fr.tp.inf112.projects.canvas.model.Style;
import fr.tp.inf112.projects.robotsim.model.motion.Motion;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;

public class Factory extends Component implements Canvas, Observable {

	private static final long serialVersionUID = 5156526483612458192L;
	
	private static final ComponentStyle DEFAULT = new ComponentStyle(5.0f);

	public static final int POSITION_OCCUPIED = -1;

	@JsonManagedReference
    private final List<Component> components;

	private transient FactoryModelChangedNotifier notifier;

	@JsonProperty
	private transient volatile boolean simulationStarted;
	
	private int pathResolution;

	public Factory() {
		this(0, 0, null, 5);
	}

	public Factory(final int width,
				   final int height,
				   final String name,
				   final int pathResolution) {
		super(null, new RectangularShape(0, 0, width, height), name);
		
		this.pathResolution = pathResolution;
		components = new CopyOnWriteArrayList<>();
		notifier = null;
		simulationStarted = false;
	}

	@JsonIgnore
	public FactoryModelChangedNotifier getNotifier() {
		// null after the factory was read back (Java or JSON): default to local notifications
		if (notifier == null) {
			notifier = new LocalFactoryModelChangedNotifier();
		}

		return notifier;
	}

	public void setNotifier(final FactoryModelChangedNotifier notifier) {
		this.notifier = notifier;
	}

	@Override
	public boolean addObserver(Observer observer) {
		return getNotifier().addObserver(observer);
	}

	@Override
	public boolean removeObserver(Observer observer) {
		return getNotifier().removeObserver(observer);
	}

	public void notifyObservers() {
		getNotifier().notifyObservers();
	}
	
	public boolean addComponent(final Component component) {
		if (components.add(component)) {
			notifyObservers();
			
			return true;
		}
		
		return false;
	}

	public boolean removeComponent(final Component component) {
		if (components.remove(component)) {
			notifyObservers();
			
			return true;
		}
		
		return false;
	}

	protected List<Component> getComponents() {
		return components;
	}

	@JsonIgnore
	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public Collection<Figure> getFigures() {
		return (Collection) components;
	}
	
	public int getPathResolution() {
		return pathResolution;
	}

	public void setPathResolution(int pathResolution) {
		this.pathResolution = pathResolution;
	}

	@Override
	public String toString() {
		return super.toString() + " components=" + components + "]";
	}
	
	public boolean isSimulationStarted() {
		return simulationStarted;
	}

	public void startSimulation() {
		if (!isSimulationStarted()) {
			this.simulationStarted = true;
			notifyObservers();

			behave();
		}
	}

	public void stopSimulation() {
		if (isSimulationStarted()) {
			this.simulationStarted = false;
			
			notifyObservers();
		}
	}

	@Override
	public boolean behave() {
		for (final Component component : getComponents()) {
			final Thread componentThread = new Thread(component, component.getName());
			componentThread.setDaemon(true);
			componentThread.start();
		}

		return true;
	}

	public synchronized int moveMobileComponentTo(final Component mobileComponent,
												  final Position targetPosition) {
		final PositionedShape targetShape = new RectangularShape(targetPosition.getxCoordinate(),
				targetPosition.getyCoordinate(), 2, 2);

		if (hasMobileComponentAt(targetShape, mobileComponent)) {
			return POSITION_OCCUPIED;
		}

		return new Motion(mobileComponent.getPosition(), targetPosition).moveToTarget();
	}
	
	@Override
	public Style getStyle() {
		return DEFAULT;
	}
	
	public synchronized boolean hasObstacleAt(final PositionedShape shape) {
		for (final Component component : getComponents()) {
			if (component.overlays(shape) && !component.canBeOverlayed(shape)) {
				return true;
			}
		}
		
		return false;
	}
	
	public synchronized boolean hasMobileComponentAt(final PositionedShape shape,
										final Component movingComponent) {
		for (final Component component : getComponents()) {
			if (component != movingComponent && component.isMobile() && component.overlays(shape)) {
				return true;
			}
		}
		
		return false;
	}
	
	public Component getMobileComponentAt(	final Position position,
											final Component ignoredComponent) {
		if (position == null) {
			return null;
		}
		
		return getMobileComponentAt(new RectangularShape(position.getxCoordinate(), position.getyCoordinate(), 2, 2), ignoredComponent);
	}
	
	public synchronized Component getMobileComponentAt(	final PositionedShape shape,
											final Component ignoredComponent) {
		if (shape == null) {
			return null;
		}
		
		for (final Component component : getComponents()) {
			if (component != ignoredComponent && component.isMobile() && component.overlays(shape)) {
				return component;
			}
		}
		
		return null;
	}
}
