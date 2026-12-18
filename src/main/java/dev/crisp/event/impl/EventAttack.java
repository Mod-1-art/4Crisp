package dev.crisp.event.impl;
import dev.crisp.event.Event;
import net.minecraft.entity.Entity;
public class EventAttack extends Event {
    private final Entity target;
    public EventAttack(Entity target) { super(true); this.target = target; }
    public Entity getTarget() { return target; }
}
