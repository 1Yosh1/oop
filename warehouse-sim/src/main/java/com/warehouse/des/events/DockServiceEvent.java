package com.warehouse.des.events;

import com.warehouse.des.AbstractSimEvent;
import com.warehouse.des.SimContext;
import com.warehouse.model.Robot;

import java.awt.Point;
import java.util.function.Consumer;

/**
 * DES Event modeling loading/unloading station dwell and service completion at docks or shelves.
 */
public class DockServiceEvent extends AbstractSimEvent {
    private final Robot robot;
    private final Point station;
    private final Consumer<SimContext> onServiceComplete;

    public DockServiceEvent(double timestamp, int priority, long seqId, Robot robot, Point station, Consumer<SimContext> onServiceComplete) {
        super(timestamp, priority, seqId);
        this.robot = robot;
        this.station = station;
        this.onServiceComplete = onServiceComplete;
    }

    @Override
    public void execute(SimContext context) {
        if (onServiceComplete != null) {
            onServiceComplete.accept(context);
        }
    }

    public Robot getRobot() { return robot; }
    public Point getStation() { return station; }
}
