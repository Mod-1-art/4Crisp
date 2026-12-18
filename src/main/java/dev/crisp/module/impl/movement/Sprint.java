package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.ModeSetting;

public class Sprint extends Module {
    private final ModeSetting mode = addMode("Mode", new String[]{"Omni","Legit","Silent"}, "Omni");

    public Sprint() { super("Sprint", "Auto-sprint — omni-directional or legit forward only", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            // 1.21.11: PlayerInput record replaces the old float movement fields
            var in = mc.player.input.playerInput;
            boolean moving = in.forward() || in.backward() || in.left() || in.right();
            if (mode.is("Omni")) {
                if (moving && !mc.player.isUsingItem()) mc.player.setSprinting(true);
            } else if (mode.is("Legit") || mode.is("Silent")) {
                if (in.forward() && !mc.player.isUsingItem()) mc.player.setSprinting(true);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
