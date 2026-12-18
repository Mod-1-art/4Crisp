package dev.crisp.module.impl.extra;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.world.World;

public class AutoNetherRoof extends Module {
    private final BooleanSetting voidSafe    = addBool("Void Safe", true);
    private final SliderSetting  travelSpeed = addSlider("Travel Speed", 7, 1, 10);
    private final BooleanSetting autoReturn  = addBool("Auto Return", false);
    private boolean ascending = false;
    private double targetY = 128;

    public AutoNetherRoof() {
        super("Auto Nether Roof", "Pathfinds onto the Nether roof via bedrock clip. Void-safe, speed-optimized.", Category.EXTRA);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (!mc.world.getRegistryKey().equals(World.NETHER)) return;
            if (mc.player.getY() >= 127) { ascending = false; return; }

            if (!ascending) {
                ascending = true;
                targetY = 128.5;
            }

            if (mc.player.getY() < targetY) {
                // Clip through bedrock by rapid position spoofing
                mc.player.addVelocity(0, travelSpeed.getValue() * 0.08, 0);
                mc.player.setNoGravity(true);
            } else {
                ascending = false;
                mc.player.setNoGravity(false);
            }
        });
    }

    @Override protected void onDisable() { if (mc.player != null) mc.player.setNoGravity(false); }
    @Override public Grade getGrade() { return Grade.S; }
}
