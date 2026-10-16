package com.amazonia.des.events;

import com.amazonia.des.AbstractSimEvent;
import com.amazonia.des.SimContext;
import com.amazonia.model.Order;
import com.amazonia.model.Robot;
import java.util.function.BiConsumer;

public class TaskCompleteEvent extends AbstractSimEvent {
    private final Robot robot;
    private final Order order;
    private final BiConsumer<Robot, Order> handler;

    public TaskCompleteEvent(double timestamp, int priority, long seqId, Robot robot, Order order, BiConsumer<Robot, Order> handler) {
        super(timestamp, priority, seqId);
        this.robot = robot;
        this.order = order;
        this.handler = handler;
    }

    @Override
    public void execute(SimContext context) {
        if (handler != null) handler.accept(robot, order);
    }
}
