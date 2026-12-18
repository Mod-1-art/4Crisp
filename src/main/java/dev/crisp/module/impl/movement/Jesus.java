package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventMotion;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;

public class Jesus extends Module {
    private final BooleanSetting lava = addBool("Lava Support", false);

    public Jesus() { super("Jesus", "Walk on water and lava surfaces", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            boolean inFluid = mc.player.isTouchingWater() || (lava.isEnabled() && mc.player.isInLava());
            if (inFluid) {
                mc.player.addVelocity(0, 0.11, 0);
                mc.player.setOnGround(true);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
