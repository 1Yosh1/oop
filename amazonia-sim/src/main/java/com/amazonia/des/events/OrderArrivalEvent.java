package com.amazonia.des.events;

import com.amazonia.des.AbstractSimEvent;
import com.amazonia.des.SimContext;
import com.amazonia.model.Order;
import java.util.function.Consumer;

public class OrderArrivalEvent extends AbstractSimEvent {
    private final Order order;
    private final Consumer<Order> handler;

    public OrderArrivalEvent(double timestamp, int priority, long seqId, Order order, Consumer<Order> handler) {
        super(timestamp, priority, seqId);
        this.order = order;
        this.handler = handler;
    }

    @Override
    public void execute(SimContext context) {
        if (handler != null) handler.accept(order);
    }

    public Order getOrder() { return order; }
}
