package fr.tp.inf112.projects.robotsim.model.extra;

import fr.tp.inf112.projects.canvas.model.Point;

public class BasicPoint implements Point {
    int xCoord, yCoord;

    public BasicPoint(int x, int y){
        xCoord = x;
        yCoord = y;
    }

    public int getxCoord() {
        return xCoord;
    }

    public int getyCoord() {
        return yCoord;
    }

    public int getxCoordinate() {
        return xCoord;
    }

    public int getyCoordinate() {
        return yCoord;
    }

    @Override
    public int compareTo(Point o) {
        return 0;
    }
}
