package com.warehouse.des.events;

import com.warehouse.des.AbstractSimEvent;
import com.warehouse.des.SimContext;
import com.warehouse.model.Order;
import com.warehouse.model.Robot;

import java.util.function.BiConsumer;

/**
 * DES Event fired when a Robot is assigned a fulfillment Task and begins execution.
 */
public class TaskStartEvent extends AbstractSimEvent {
    private final Robot robot;
    private final Order order;
    private final BiConsumer<Robot, Order> action;

    public TaskStartEvent(double timestamp, int priority, long seqId, Robot robot, Order order, BiConsumer<Robot, Order> action) {
        super(timestamp, priority, seqId);
        this.robot = robot;
        this.order = order;
        this.action = action;
    }

    @Override
    public void execute(SimContext context) {
        if (action != null) {
            action.accept(robot, order);
        }
    }

    public Robot getRobot() { return robot; }
    public Order getOrder() { return order; }
}
