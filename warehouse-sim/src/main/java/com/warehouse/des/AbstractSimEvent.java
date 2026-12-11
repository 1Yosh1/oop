package com.warehouse.des;

public abstract class AbstractSimEvent implements SimEvent {
    private final double timestamp;
    private final int priority;
    private final long seqId;

    public AbstractSimEvent(double timestamp, int priority, long seqId) {
        this.timestamp = timestamp;
        this.priority = priority;
        this.seqId = seqId;
    }

    @Override public double timestamp() { return timestamp; }
    @Override public int priority() { return priority; }
    @Override public long seqId() { return seqId; }
}
