package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventMotion;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.EntityUtil;
import dev.crisp.util.RotationUtil;
import net.minecraft.entity.player.PlayerEntity;

public class SilentAim extends Module {
    private final ModeSetting   mode = addMode("Mode", new String[]{"Silent","Lock","Smooth"}, "Silent");
    private final SliderSetting fov  = addSlider("FOV", 90, 10, 180);
    private final SliderSetting smoothSpeed = addSlider("Smooth Speed", 5, 1, 10);

    private float smoothYaw, smoothPitch;

    public SilentAim() { super("Silent Aim", "Silent lock-on, full lock, or smooth aim assist modes", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventMotion.class, e -> {
            if (!e.isPre() || mc.player == null) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(10.0);
            if (target == null) return;

            float[] needed = RotationUtil.getRotations(target);
            float yawDiff   = Math.abs(needed[0] - mc.player.getYaw());
            float pitchDiff = Math.abs(needed[1] - mc.player.getPitch());
            if (yawDiff > fov.getValue() / 2f && pitchDiff > fov.getValue() / 2f) return;

            switch (mode.getValue()) {
                case "Silent" -> {
                    // Send rotations to server without changing client view
                    e.setYaw(needed[0]);
                    e.setPitch(needed[1]);
                }
                case "Lock" -> {
                    mc.player.setYaw(needed[0]);
                    mc.player.setPitch(needed[1]);
                    e.setYaw(needed[0]);
                    e.setPitch(needed[1]);
                }
                case "Smooth" -> {
                    float speed = smoothSpeed.getFloat() * 0.1f;
                    smoothYaw   += (needed[0] - smoothYaw) * speed;
                    smoothPitch += (needed[1] - smoothPitch) * speed;
                    mc.player.setYaw(smoothYaw);
                    mc.player.setPitch(smoothPitch);
                    e.setYaw(smoothYaw);
                    e.setPitch(smoothPitch);
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
