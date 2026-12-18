package dev.crisp.event.impl;
import dev.crisp.event.Event;
public class EventKey extends Event {
    private final int key;
    public EventKey(int key) { this.key = key; }
    public int getKey() { return key; }
}
