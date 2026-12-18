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
            // Using item slow is cancelled via MixinMovementInput
            // This flag is read by the mixin
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
