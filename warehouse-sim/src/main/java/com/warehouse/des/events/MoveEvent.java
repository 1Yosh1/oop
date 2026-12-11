package com.warehouse.des.events;

import com.warehouse.des.AbstractSimEvent;
import com.warehouse.des.SimContext;

import java.util.function.Consumer;

/**
 * DES Event driving discrete spatial movement, battery physics, and traffic resolution steps
 * on the {@link com.warehouse.des.SimulationEngine} event calendar.
 */
public class MoveEvent extends AbstractSimEvent {
    private final Consumer<SimContext> stepHandler;

    public MoveEvent(double timestamp, int priority, long seqId, Consumer<SimContext> stepHandler) {
        super(timestamp, priority, seqId);
        this.stepHandler = stepHandler;
    }

    @Override
    public void execute(SimContext context) {
        if (stepHandler != null) {
            stepHandler.accept(context);
        }
    }
}
