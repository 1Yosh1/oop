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
        if (capacity <= 0) {
            throw new IllegalArgumentException("CapacityResource capacity must be positive: " + capacity);
        }
        this.id = id != null ? id : "RES";
        this.capacity = capacity;
    }

    public synchronized void acquire(String requesterId, SimContext ctx, Consumer<SimContext> onGranted) {
        Consumer<SimContext> callback = onGranted != null ? onGranted : c -> {};
        if (activeAllocations < capacity) {
            activeAllocations++;
            callback.accept(ctx);
        } else {
            waitQueue.add(new ResourceRequest(requesterId, ctx != null ? ctx.getCurrentTime() : 0.0, callback));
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
