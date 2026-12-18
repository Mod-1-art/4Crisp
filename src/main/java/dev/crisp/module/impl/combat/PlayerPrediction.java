package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.EntityUtil;
import dev.crisp.util.RotationUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class PlayerPrediction extends Module {
    private final SliderSetting factor = addSlider("Prediction Factor", 5, 1, 10);
    private Vec3d lastPos = Vec3d.ZERO;
    private Vec3d velocity = Vec3d.ZERO;

    public PlayerPrediction() { super("Player Prediction", "Predicts enemy movement for consistent hit registration", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(8.0);
            if (target == null) { lastPos = Vec3d.ZERO; return; }

            Vec3d currentPos = target.getEntityPos();
            if (!lastPos.equals(Vec3d.ZERO)) {
                velocity = currentPos.subtract(lastPos);
            }
            lastPos = currentPos;

            // Predict future position
            double predFactor = factor.getValue() * 0.1;
            Vec3d predicted = currentPos.add(velocity.multiply(predFactor));

            // Aim at predicted position
            float[] rots = RotationUtil.getRotations(predicted.x, predicted.y + target.getStandingEyeHeight() / 2, predicted.z);
            mc.player.setYaw(rots[0]);
            mc.player.setPitch(rots[1]);
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
