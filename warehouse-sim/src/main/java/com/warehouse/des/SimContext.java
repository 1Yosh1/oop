package com.warehouse.des;

/**
 * Context provided to SimEvent execution.
 */
public interface SimContext {
    double getCurrentTime();
    long nextSequenceId();
    void schedule(SimEvent event);
}
