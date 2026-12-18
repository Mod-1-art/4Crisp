package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;

public class SafeWalk extends Module {
    public SafeWalk() { super("Safe Walk", "Prevents walking off edges — sneak-like collision", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            mc.player.setSneaking(true); // Safe-walk via sneak flag in movement mixin
        });
    }

    @Override protected void onDisable() {
        if (mc.player != null) mc.player.setSneaking(false);
    }

    @Override public Grade getGrade() { return Grade.S; }
}
