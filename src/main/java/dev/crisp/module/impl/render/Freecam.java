package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;

public class Freecam extends Module {
    private final SliderSetting  speed  = addSlider("Speed", 1.0, 0.1, 5.0);
    private final BooleanSetting noClip = addBool("No Clip", true);
    // Stores real player position while freecam is active
    private double savedX, savedY, savedZ;

    public Freecam() { super("Freecam", "Detach camera from body. Body stays in place server-side.", Category.RENDER); }

    @Override protected void onEnable() {
        if (mc.player == null) { setEnabled(false); return; }
        savedX = mc.player.getX();
        savedY = mc.player.getY();
        savedZ = mc.player.getZ();
        mc.player.setNoGravity(true);
    }

    @Override protected void onDisable() {
        if (mc.player == null) return;
        mc.player.setNoGravity(false);
        mc.player.setPos(savedX, savedY, savedZ);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            mc.player.setVelocity(0, 0, 0);
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
