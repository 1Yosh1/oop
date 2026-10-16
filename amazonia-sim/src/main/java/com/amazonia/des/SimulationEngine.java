package com.amazonia.des;

import java.util.PriorityQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Min-heap discrete event simulation kernel.
 */
public class SimulationEngine implements SimContext {
    private double currentTime = 0.0;
    private final PriorityQueue<SimEvent> eventQueue = new PriorityQueue<>();
    private final AtomicLong seqGenerator = new AtomicLong(0);
    private volatile boolean running = false;

    @Override
    public double getCurrentTime() { return currentTime; }

    @Override
    public long nextSequenceId() { return seqGenerator.incrementAndGet(); }

    @Override
    public synchronized void schedule(SimEvent event) {
        if (event == null) return;
        eventQueue.add(event);
    }

    public synchronized void runUntil(double stopTime) {
        running = true;
        while (running && !eventQueue.isEmpty()) {
            SimEvent next = eventQueue.peek();
            if (next.timestamp() > stopTime) break;
            eventQueue.poll();
            currentTime = next.timestamp();
            next.execute(this);
        }
        currentTime = Math.max(currentTime, stopTime);
        running = false;
    }

    public synchronized void clear() {
        eventQueue.clear();
        currentTime = 0.0;
        seqGenerator.set(0);
        running = false;
    }

    public synchronized int getPendingEventCount() { return eventQueue.size(); }
    public void stop() { running = false; }
}
