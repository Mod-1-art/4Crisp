package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.entity.EntityPose;

public class ElytraFly extends Module {
    private final SliderSetting  speed       = addSlider("Speed", 1.5, 0.5, 5.0);
    private final BooleanSetting autoFirework= addBool("Auto Firework", false);
    private final BooleanSetting boost       = addBool("Boost Mode", false);

    public ElytraFly() { super("Elytra Fly", "Enhanced elytra speed and precision control", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            var chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
            if (chest.getItem() != Items.ELYTRA) return;
            // Confirmed: 1.21.11 renamed EntityPose.FALL_FLYING → GLIDING
            // (same enum GLIDING that was FALL_FLYING in every version
            // through 1.21.7, renamed specifically in the yarn-1.21.11+build.4 docs).
            if (mc.player.getPose() != EntityPose.GLIDING) return;
            double yaw   = Math.toRadians(mc.player.getYaw());
            double pitch = Math.toRadians(mc.player.getPitch());
            double spd   = speed.getValue() * 0.1;
            mc.player.setVelocity(
                -Math.sin(yaw) * Math.cos(pitch) * spd,
                -Math.sin(pitch) * spd,
                 Math.cos(yaw) * Math.cos(pitch) * spd
            );
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
