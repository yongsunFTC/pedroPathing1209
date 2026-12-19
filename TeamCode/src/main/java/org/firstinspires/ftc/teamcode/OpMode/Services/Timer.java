package org.firstinspires.ftc.teamcode.OpMode.Services;

/**
 * Simple stopwatch / countdown timer.
 *
 * Usage:
 *   Timer timer = new Timer();          // starts running right away
 *   timer.seconds();                    // time since start
 *
 *   Timer countdown = new Timer(2.0);   // 2 second countdown
 *   if (countdown.isDone()) { ... }     // true once 2 seconds have passed
 *   countdown.remaining();              // seconds left (never below 0)
 *
 *   timer.pause();  timer.resume();  timer.reset();
 */
public class Timer {

    private long startNanos;       // when the current run started
    private long pausedNanos = 0;  // elapsed time saved while paused
    private boolean running;
    private double durationSeconds; // for countdowns; 0 means plain stopwatch

    /** Stopwatch that starts now. */
    public Timer() {
        this(0);
    }

    /** Countdown of the given length that starts now. */
    public Timer(double durationSeconds) {
        this.durationSeconds = durationSeconds;
        reset();
    }

    /** Restart from zero and keep running. */
    public void reset() {
        startNanos = System.nanoTime();
        pausedNanos = 0;
        running = true;
    }

    /** Restart from zero with a new countdown length. */
    public void reset(double durationSeconds) {
        this.durationSeconds = durationSeconds;
        reset();
    }

    /** Freeze the timer. */
    public void pause() {
        if (running) {
            pausedNanos += System.nanoTime() - startNanos;
            running = false;
        }
    }

    /** Continue after pause(). */
    public void resume() {
        if (!running) {
            startNanos = System.nanoTime();
            running = true;
        }
    }

    public boolean isRunning() {
        return running;
    }

    /** Elapsed time in nanoseconds. */
    public long nanoseconds() {
        return running ? pausedNanos + (System.nanoTime() - startNanos) : pausedNanos;
    }

    /** Elapsed time in milliseconds. */
    public double milliseconds() {
        return nanoseconds() / 1e6;
    }

    /** Elapsed time in seconds. */
    public double seconds() {
        return nanoseconds() / 1e9;
    }

    /** Seconds left on the countdown (0 when done, or for a plain stopwatch). */
    public double remaining() {
        return Math.max(0, durationSeconds - seconds());
    }

    /** True once the countdown length has passed. */
    public boolean isDone() {
        return seconds() >= durationSeconds;
    }

    /** True once the given number of seconds has passed since reset. */
    public boolean hasElapsed(double seconds) {
        return seconds() >= seconds;
    }

    @Override
    public String toString() {
        double s = seconds();
        int minutes = (int) (s / 60);
        return String.format("%d:%05.2f", minutes, s - minutes * 60);
    }
}
