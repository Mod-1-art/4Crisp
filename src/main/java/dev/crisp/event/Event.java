package dev.crisp.event;

public abstract class Event {
    private boolean cancelled = false;
    private boolean cancellable = false;

    public Event() {}
    public Event(boolean cancellable) { this.cancellable = cancellable; }

    public boolean isCancelled()  { return cancelled; }
    public boolean isCancellable(){ return cancellable; }
    public void cancel() {
        if (cancellable) cancelled = true;
    }
}
