package com.warehouse.des;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.Consumer;

/**
 * Capacity-constrained resource representing physical docks, chargers, or stations.
 */
public class CapacityResource {
    private final String id;
    private final int capacity;
    private int activeAllocations = 0;
    private final Queue<ResourceRequest> waitQueue = new ArrayDeque<>();

    public record ResourceRequest(String requesterId, double requestTime, Consumer<SimContext> onGranted) {}

    public CapacityResource(String id, int capacity) {
        this.id = id;
        this.capacity = capacity;
    }

    public synchronized void acquire(String requesterId, SimContext ctx, Consumer<SimContext> onGranted) {
        if (activeAllocations < capacity) {
            activeAllocations++;
            onGranted.accept(ctx);
        } else {
            waitQueue.add(new ResourceRequest(requesterId, ctx != null ? ctx.getCurrentTime() : 0.0, onGranted));
        }
    }

    public synchronized void release(SimContext ctx) {
        if (activeAllocations <= 0) return;
        activeAllocations--;
        if (!waitQueue.isEmpty()) {
            ResourceRequest next = waitQueue.poll();
            activeAllocations++;
            next.onGranted().accept(ctx);
        }
    }

    public synchronized int getQueueLength() { return waitQueue.size(); }
    public synchronized int getActiveAllocations() { return activeAllocations; }
    public synchronized int getAvailableCapacity() { return Math.max(0, capacity - activeAllocations); }
    public String getId() { return id; }
    public int getCapacity() { return capacity; }
    public synchronized void reset() {
        activeAllocations = 0;
        waitQueue.clear();
    }
}
