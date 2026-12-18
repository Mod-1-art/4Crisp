package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;

public class SafeFlight extends Module {
    private final BooleanSetting autoLevel  = addBool("Auto Level", true);
    private final BooleanSetting groundCheck= addBool("Ground Check", true);

    public SafeFlight() { super("Safe Flight", "Controlled flight that prevents unintended descents and crashes", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (!mc.player.getAbilities().flying) return;
            // 1.21.11: Input.jumping/sneaking fields replaced by playerInput.jump()/sneak()
            var in = mc.player.input.playerInput;
            if (autoLevel.isEnabled() && !in.jump() && !in.sneak()) {
                double vy = mc.player.getVelocity().y;
                if (Math.abs(vy) > 0.01) mc.player.setVelocity(mc.player.getVelocity().x, vy * 0.7, mc.player.getVelocity().z);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
