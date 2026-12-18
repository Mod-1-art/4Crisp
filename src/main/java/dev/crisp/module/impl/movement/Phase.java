package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventMotion;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.event.impl.EventTick;

public class Phase extends Module {
    private final SliderSetting distance = addSlider("Distance", 1.0, 0.5, 3.0);

    public Phase() { super("Phase / Clip", "Move through solid blocks via packet manipulation", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (!mc.player.horizontalCollision) return;
            double yaw = Math.toRadians(mc.player.getYaw());
            mc.player.setPosition(
                mc.player.getX() - Math.sin(yaw) * distance.getValue(),
                mc.player.getY(),
                mc.player.getZ() + Math.cos(yaw) * distance.getValue());
        });
        bus.subscribe(EventMotion.class, e -> {
            if (!e.isPre() || mc.player == null) return;
            // Phase works by bypassing collision in the motion mixin
            // Active flag read by MixinMovementInput to disable block collision
        });
    }

    @Override public Grade getGrade() { return Grade.B; }
}
