package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.RotationUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

public class AimAssist extends Module {
    private final SliderSetting range = addSlider("Range", 8.0, 1.0, 12.0);
    private final SliderSetting fov = addSlider("FOV", 360.0, 10.0, 360.0);
    private final SliderSetting speed = addSlider("Speed", 1.0, 0.1, 2.0);
    private final BooleanSetting onlyAttacking = addBool("Only While Attacking", true);
    private final BooleanSetting vertical = addBool("Vertical", true);
    private final Random rng = new Random();
    private int cooldown;

    public AimAssist() {
        super("Aim Assist", "Human-like crosshair aim assistance", Category.COMBAT);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null) return;
        if (onlyAttacking.isEnabled() && !mc.options.attackKey.isPressed()) return;
        LivingEntity target = findTarget();
        if (target == null) return;

        float[] rotations = RotationUtil.getRotations(target);
        float deltaYaw = MathHelper.wrapDegrees(rotations[0] - mc.player.getYaw());
        float deltaPitch = rotations[1] - mc.player.getPitch();
        mc.player.setYaw(mc.player.getYaw() + deltaYaw * speed.getFloat() / 10.0f);
        if (vertical.isEnabled()) {
            mc.player.setPitch(mc.player.getPitch() + deltaPitch * speed.getFloat() / 10.0f);
        }
        if (cooldown > 0) cooldown--;
    }

    private LivingEntity findTarget() {
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (var entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive()) continue;
            double distance = mc.player.distanceTo(living);
            if (distance > range.getValue()) continue;
            float[] rotations = RotationUtil.getRotations(living);
            double deltaYaw = Math.abs(MathHelper.wrapDegrees(rotations[0] - mc.player.getYaw()));
            if (deltaYaw > fov.getValue() / 2.0) continue;
            double score = deltaYaw + distance * 0.05;
            if (score < bestScore) {
                bestScore = score;
                best = living;
            }
        }
        return best;
    }
}
