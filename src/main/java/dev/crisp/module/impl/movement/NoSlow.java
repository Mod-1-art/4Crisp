package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;

public class NoSlow extends Module {
    public NoSlow() { super("No Slow", "Removes slowdown from using items and walking through blocks", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (mc.player.isUsingItem()) {
                var v = mc.player.getVelocity();
                mc.player.setVelocity(v.x * 1.08, v.y, v.z * 1.08);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
