package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.SliderSetting;

public class Step extends Module {
    private final SliderSetting height = addSlider("Step Height", 1.0, 0.5, 1.0);
    private final BooleanSetting stepOnCollision = addBool("Step on Collision", true);

    public Step() { super("Step", "Step up blocks instantly without jumping (pending 1.21.11 Mixin rework)", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, event -> {
            if (mc.player == null || !stepOnCollision.isEnabled() || !mc.player.horizontalCollision) return;
            mc.player.setPosition(mc.player.getX(), mc.player.getY() + height.getValue(), mc.player.getZ());
        });
    }

    @Override public Grade getGrade() { return Grade.WIP; }
}
