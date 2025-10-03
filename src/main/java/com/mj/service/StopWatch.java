package com.mj.service;

public class StopWatch {
    private long startTime;
    private long endTime;
    private boolean running;

    public void start() {
        this.startTime = System.nanoTime();
        this.running = true;
    }

    // Stop the stopwatch
    public void stop() {
        this.endTime = System.nanoTime();
        this.running = false;
    }

    // Get elapsed time in milliseconds
    public long getElapsedTimeMillis() {
        long elapsed;
        if (running) {
            elapsed = System.nanoTime() - startTime;
        } else {
            elapsed = endTime - startTime;
        }
        return elapsed / 1_000_000;
    }

    // Get elapsed time in seconds
    public double getElapsedTimeSeconds() {
        return getElapsedTimeMillis() / 1000.0;
    }
}
