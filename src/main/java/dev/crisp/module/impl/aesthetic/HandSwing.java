package dev.crisp.module.impl.aesthetic;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.mixin.AccessorLivingEntity;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;

public class HandSwing extends Module {
    private final SliderSetting speed = addSlider("Swing Speed", 6, 1, 10);

    public HandSwing() { super("Hand Swing", "Customizes hand swing animation speed via accessor mixin", Category.AESTHETIC); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            // Uses the AccessorLivingEntity mixin interface — legal, non-reflective access
            AccessorLivingEntity accessor = (AccessorLivingEntity) mc.player;
            int current = accessor.getHandSwingTicks();
            if (current > 0) {
                accessor.setHandSwingTicks(Math.max(0, current - speed.getInt() / 2));
            }
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
