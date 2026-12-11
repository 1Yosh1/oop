package com.warehouse.des.events;

import com.warehouse.des.AbstractSimEvent;
import com.warehouse.des.SimContext;
import com.warehouse.model.Robot;
import java.util.function.Consumer;

public class ChargingCompletedEvent extends AbstractSimEvent {
    private final Robot robot;
    private final Consumer<Robot> callback;

    public ChargingCompletedEvent(double timestamp, int priority, long seqId, Robot robot, Consumer<Robot> callback) {
        super(timestamp, priority, seqId);
        this.robot = robot;
        this.callback = callback;
    }

    @Override
    public void execute(SimContext context) {
        if (callback != null) callback.accept(robot);
    }
}
