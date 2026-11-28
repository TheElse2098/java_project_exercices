package fr.tp.inf112.projects.robotsim.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import fr.tp.inf112.projects.canvas.model.Style;
import fr.tp.inf112.projects.canvas.model.impl.RGBColor;
import fr.tp.inf112.projects.robotsim.model.path.AbstractFactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.path.FactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.shapes.CircularShape;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;

public class Robot extends Component {
	
	private static final long serialVersionUID = -1218857231970296747L;

	private static final Style STYLE = new ComponentStyle(RGBColor.GREEN, RGBColor.BLACK, 3.0f, null);

	private static final Style BLOCKED_STYLE = new ComponentStyle(RGBColor.RED, RGBColor.BLACK, 3.0f, new float[]{4.0f});

	@JsonProperty
	private final Battery battery;

	@JsonProperty
	private int speed;

	@JsonProperty
	private List<Component> targetComponents;

	private transient Iterator<Component> targetComponentsIterator;
	
	@JsonProperty
	private Component currTargetComponent;
	
	private transient Iterator<Position> currentPathPositionsIter;

	@JsonProperty
	private transient boolean blocked;
	
	private volatile Position blockedTargetPosition;

	private transient Position nextPosition;

	@JsonProperty
	private FactoryPathFinder pathFinder;

	public Robot(){
		this(null, null, null, null, null);
	}

	public Robot(final Factory factory,
				 final FactoryPathFinder pathFinder,
				 final CircularShape shape,
				 final Battery battery,
				 final String name ) {
		super(factory, shape, name);
		
		this.pathFinder = pathFinder;
		
		this.battery = battery;
		
		targetComponents = new ArrayList<>();
		currTargetComponent = null;
		currentPathPositionsIter = null;
		speed = 5;
		blocked = false;
		blockedTargetPosition = null;
		nextPosition = null;
	}

	@Override
	public String toString() {
		return super.toString() + " battery=" + battery + "]";
	}

	protected int getSpeed() {
		return speed;
	}

	protected void setSpeed(final int speed) {
		this.speed = speed;
	}
	
	public Position getBlockedTargetPosition() {
		return blockedTargetPosition;
	}
	
	private List<Component> getTargetComponents() {
		if (targetComponents == null) {
			targetComponents = new ArrayList<>();
		}
		
		return targetComponents;
	}
	
	public boolean addTargetComponent(final Component targetComponent) {
		return getTargetComponents().add(targetComponent);
	}
	
	public boolean removeTargetComponent(final Component targetComponent) {
		return getTargetComponents().remove(targetComponent);
	}
	
	@Override
	public boolean isMobile() {
		return true;
	}

	@Override
	public boolean behave() {
		if (getTargetComponents().isEmpty()) {
			return false;
		}
		
		if (currTargetComponent == null || hasReachedCurrentTarget()) {
			currTargetComponent = nextTargetComponentToVisit();
			
			computePathToCurrentTargetComponent();
		}
		else if (currentPathPositionsIter == null) {
			// Factory restored from a serialized form: the path iterator is transient so it
			// is null here, while the current target component has been restored. Rebuild the
			// path towards it instead of dereferencing a null iterator.
			computePathToCurrentTargetComponent();
		}

		return moveToNextPathPosition() != 0;
	}
		
	private Component nextTargetComponentToVisit() {
		if (targetComponentsIterator == null || !targetComponentsIterator.hasNext()) {
			targetComponentsIterator = getTargetComponents().iterator();
		}
		
		return targetComponentsIterator.hasNext() ? targetComponentsIterator.next() : null;
	}

	private int moveToNextPathPosition() {
		if (!currentPathPositionsIter.hasNext()) {

			if (!blocked) {
				blocked = true;
				notifyObservers();
			}

			return 0;
		}

		final Position targetPosition = getTargetPosition();

		int displacement = getFactory().moveMobileComponentTo(this, targetPosition);

		if (displacement == Factory.POSITION_OCCUPIED) {
			this.blockedTargetPosition = targetPosition;

			if (isLivelyLocked()) {
				final Position freeNeighbouringPosition = findFreeNeighbouringPosition();

				if (freeNeighbouringPosition != null) {
					nextPosition = freeNeighbouringPosition;
					displacement = moveToNextPathPosition();
					computePathToCurrentTargetComponent();

					return displacement;
				}
			}

			return 0;
		}

		this.blockedTargetPosition = null;
		blocked = false;

		if (displacement != 0) {
			notifyObservers();
		}

		return displacement;
	}

	private Position findFreeNeighbouringPosition() {
		final int step = getFactory().getPathResolution();
		final int currX = getPosition().getxCoordinate();
		final int currY = getPosition().getyCoordinate();
		final int width = getWidth();
		final int height = getHeight();
		final int factoryWidth = getFactory().getWidth();
		final int factoryHeight = getFactory().getHeight();

		// Try directions perpendicular to the blocked axis first — moving parallel to
		// the corridor would just step onto the other robot's path and keep the livelock.
		final int[][] offsets;
		if (blockedTargetPosition != null) {
			final int dx = blockedTargetPosition.getxCoordinate() - currX;
			final int dy = blockedTargetPosition.getyCoordinate() - currY;
			if (Math.abs(dx) >= Math.abs(dy)) {
				offsets = new int[][] { { 0, step }, { 0, -step }, { -dx, 0 }, { dx, 0 } };
			}
			else {
				offsets = new int[][] { { step, 0 }, { -step, 0 }, { 0, -dy }, { 0, dy } };
			}
		}
		else {
			offsets = new int[][] { { step, 0 }, { -step, 0 }, { 0, step }, { 0, -step } };
		}

		for (final int[] offset : offsets) {
			if (offset[0] == 0 && offset[1] == 0) {
				continue;
			}

			final int candidateX = currX + offset[0];
			final int candidateY = currY + offset[1];

			if (candidateX < 0 || candidateY < 0
					|| candidateX + width > factoryWidth
					|| candidateY + height > factoryHeight) {
				continue;
			}

			final PositionedShape candidateShape = new RectangularShape(candidateX, candidateY, width, height);

			if (!getFactory().hasObstacleAt(candidateShape)
					&& !getFactory().hasMobileComponentAt(candidateShape, this)) {
				return new Position(candidateX, candidateY);
			}
		}

		return null;
	}
	
	private void computePathToCurrentTargetComponent() {
		if (pathFinder instanceof AbstractFactoryPathFinder<?, ?> finder && finder.getFactoryModel() == null) {
			finder.setFactoryModel(getFactory());
		}
		final List<Position> currentPathPositions = pathFinder.findPath(this, currTargetComponent);
		currentPathPositionsIter = currentPathPositions.iterator();
	}
	
	private Position getTargetPosition() {
		// A sidestep position set by the livelock recovery takes priority and is consumed,
		// so computeMotion() targets the free neighbour instead of the (blocked) path step.
		if (nextPosition != null) {
			final Position sidestep = nextPosition;
			nextPosition = null;
			return sidestep;
		}

		// If a target position was memorized, it means that the robot was blocked during the last iteration
		// so it waited for another robot to pass. So try to move to this memorized position otherwise move to
		// the next position from the path
		return this.blockedTargetPosition == null ? currentPathPositionsIter.next() : this.blockedTargetPosition;
	}

	@JsonIgnore
	public boolean isLivelyLocked() {
	    if (blockedTargetPosition == null) {
	        return false;
	    }
			
	    final Component otherComponent = getFactory().getMobileComponentAt(blockedTargetPosition,     
	                                                                   this);

	    if (otherComponent instanceof Robot)  {
		    return getPosition().equals(((Robot) otherComponent).getBlockedTargetPosition());
	    }
	    
	    return false;
	}

	private boolean hasReachedCurrentTarget() {
		return getPositionedShape().overlays(currTargetComponent.getPositionedShape());
	}
	
	@Override
	public boolean canBeOverlayed(final PositionedShape shape) {
		return true;
	}
	
	@Override
	public Style getStyle() {
		return blocked ? BLOCKED_STYLE : STYLE;
	}
}
