package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.module.ModuleManager;

public class Reach extends Module {
    private final SliderSetting attackDistance = addSlider("Attack Distance", 3.2, 1.0, 3.5);
    private final SliderSetting blockDistance = addSlider("Block Distance", 4.5, 1.0, 4.8);

    public Reach() { super("Reach", "Extends attack reach beyond vanilla range", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            // Reach is enforced at attack packet level via MixinClientPlayerInteractionManager
            // Value is read by the mixin at attack time
        });
    }

    public double getReachValue() { return attackDistance.getValue(); }
    public double getBlockReachValue() { return blockDistance.getValue(); }

    @Override public Grade getGrade() { return Grade.S; }
}
