package com.warehouse.des;

/**
 * Discrete Event Simulation event interface.
 * Orders events by timestamp, priority, and sequence ID.
 */
public interface SimEvent extends Comparable<SimEvent> {
    double timestamp();
    int priority();
    long seqId();
    void execute(SimContext context);

    @Override
    default int compareTo(SimEvent o) {
        int cmp = Double.compare(this.timestamp(), o.timestamp());
        if (cmp != 0) return cmp;
        cmp = Integer.compare(this.priority(), o.priority());
        if (cmp != 0) return cmp;
        return Long.compare(this.seqId(), o.seqId());
    }
}
