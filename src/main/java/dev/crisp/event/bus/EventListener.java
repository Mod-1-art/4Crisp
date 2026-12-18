package dev.crisp.event.bus;
import dev.crisp.event.Event;

@FunctionalInterface
public interface EventListener<T extends Event> {
    void onEvent(T event);
}
