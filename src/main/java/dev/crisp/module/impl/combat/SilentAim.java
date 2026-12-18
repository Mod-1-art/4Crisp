package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventMotion;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.EntityUtil;
import dev.crisp.util.RotationUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import java.util.Random;

public class SilentAim extends Module {
    private final ModeSetting   mode = addMode("Mode", new String[]{"Silent","Lock","Smooth"}, "Silent");
    private final SliderSetting fov  = addSlider("FOV", 90, 10, 180);
    private final SliderSetting smoothSpeed = addSlider("Smooth Speed", 5, 1, 10);

    private float smoothYaw, smoothPitch;
    private final SliderSetting range = addSlider("Range", 8.0, 1.0, 12.0);
    private final Random rng = new Random();
    private int cooldown;

    public SilentAim() { super("Silent Aim", "Silent lock-on, full lock, or smooth aim assist modes", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventMotion.class, e -> {
            if (!e.isPre() || mc.player == null) return;
            if (!mc.options.attackKey.isPressed()) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(range.getValue());
            if (target == null) return;

            float[] needed = RotationUtil.getRotations(target);
            double yawDiff = Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(needed[0] - mc.player.getYaw()));
            if (yawDiff > fov.getValue() / 2.0) return;
            e.setYaw(needed[0]);
            e.setPitch(needed[1]);
        });
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.interactionManager == null) return;
            if (!mc.options.attackKey.isPressed()) return;
            if (cooldown > 0) { cooldown--; return; }
            PlayerEntity target = EntityUtil.getNearestPlayer(range.getValue());
            if (target == null) return;
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
            cooldown = 12 + rng.nextInt(3);
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
