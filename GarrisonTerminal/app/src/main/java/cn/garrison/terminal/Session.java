package cn.garrison.terminal;

/** Session controls only. No recognition or input automation is implemented. */
public final class Session {
    public enum State { STOPPED, RUNNING, PAUSED }
    private State state = State.STOPPED;
    private long startedAt, elapsed;
    public synchronized void start(long now) {
        if (state == State.RUNNING) return;
        if (state == State.STOPPED) elapsed = 0;
        startedAt = now; state = State.RUNNING;
    }
    public synchronized void pause(long now) {
        if (state != State.RUNNING) return;
        elapsed += Math.max(0, now - startedAt); state = State.PAUSED;
    }
    public synchronized void stop() { state = State.STOPPED; elapsed = 0; }
    public synchronized State state() { return state; }
    public synchronized long elapsed(long now) { return elapsed + (state == State.RUNNING ? Math.max(0, now - startedAt) : 0); }
}
