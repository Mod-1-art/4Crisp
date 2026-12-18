package dev.crisp.event.bus;

import dev.crisp.event.Event;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class EventBus {
    private final Map<Class<? extends Event>, CopyOnWriteArrayList<EventListener<? extends Event>>> listeners = new ConcurrentHashMap<>();
    private final Map<Class<? extends Event>, Set<EventListener<? extends Event>>> registeredListeners = new ConcurrentHashMap<>();
    private final Map<Object, CopyOnWriteArrayList<Subscription>> ownedSubscriptions = new ConcurrentHashMap<>();
    private final ThreadLocal<Object> subscriptionOwner = new ThreadLocal<>();

    public <T extends Event> void subscribe(Class<T> type, EventListener<T> listener) {
        Set<EventListener<? extends Event>> registered = registeredListeners.computeIfAbsent(
            type, k -> ConcurrentHashMap.newKeySet());
        if (!registered.add(listener)) return;
        listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(listener);
        Object owner = subscriptionOwner.get();
        if (owner != null) {
            ownedSubscriptions.computeIfAbsent(owner, k -> new CopyOnWriteArrayList<>())
                .add(new Subscription(type, listener));
        }
    }

    public <T extends Event> void unsubscribe(Class<T> type, EventListener<T> listener) {
        List<EventListener<? extends Event>> list = listeners.get(type);
        if (list != null && list.remove(listener)) {
            Set<EventListener<? extends Event>> registered = registeredListeners.get(type);
            if (registered != null) registered.remove(listener);
        }
    }

    public void subscribeOwned(Object owner, Runnable registrations) {
        Object previousOwner = subscriptionOwner.get();
        subscriptionOwner.set(Objects.requireNonNull(owner));
        try {
            registrations.run();
        } finally {
            if (previousOwner == null) subscriptionOwner.remove();
            else subscriptionOwner.set(previousOwner);
        }
    }

    public void unsubscribeOwned(Object owner) {
        List<Subscription> subscriptions = ownedSubscriptions.remove(owner);
        if (subscriptions == null) return;
        for (Subscription subscription : subscriptions) {
            List<EventListener<? extends Event>> list = listeners.get(subscription.type());
            if (list != null && list.remove(subscription.listener())) {
                Set<EventListener<? extends Event>> registered = registeredListeners.get(subscription.type());
                if (registered != null) registered.remove(subscription.listener());
            }
        }
    }

    @SuppressWarnings("unchecked")
    public <T extends Event> void post(T event) {
        List<EventListener<? extends Event>> list = listeners.get(event.getClass());
        if (list == null) return;
        for (EventListener<? extends Event> l : list) {
            ((EventListener<T>) l).onEvent(event);
            if (event.isCancelled()) break;
        }
    }

    private record Subscription(Class<? extends Event> type, EventListener<? extends Event> listener) {}
}
