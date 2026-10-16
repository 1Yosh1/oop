package com.amazonia.simulation;

import com.amazonia.model.Package;
import java.awt.Point;

/**
 * Command Pattern interface encapsulating warehouse work requests (Origin, Destination, Priority).
 */
public interface TaskCommand {
    void execute();
    Point getOrigin();
    Point getDestination();
    Package.Priority getPriority();
    String getDescription();
}
