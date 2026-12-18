package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.EntityUtil;
import net.minecraft.entity.player.PlayerEntity;

public class TargetStrafe extends Module {
    private final SliderSetting  speed      = addSlider("Speed", 1.5, 0.5, 3.0);
    private final BooleanSetting reverseHit = addBool("Reverse On Hit", true);
    private float angle = 0f;
    private boolean direction = true;
    private long lastHit = 0;

    public TargetStrafe() { super("Target Strafe+", "Advanced strafing and circling logic around current target", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(6.0);
            if (target == null) return;

            if (reverseHit.isEnabled() && mc.player.hurtTime > 0 && System.currentTimeMillis() - lastHit > 500) {
                direction = !direction;
                lastHit = System.currentTimeMillis();
            }

            angle += (direction ? 1 : -1) * speed.getFloat() * 2.5f;
            double rad = Math.toRadians(angle);
            double dist = 3.0;
            double tx = target.getX() + Math.sin(rad) * dist;
            double tz = target.getZ() + Math.cos(rad) * dist;

            double dx = tx - mc.player.getX();
            double dz = tz - mc.player.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 0.01) {
                mc.player.addVelocity(dx / len * 0.18, 0, dz / len * 0.18);
            }

            // Face the target
            double fx = target.getX() - mc.player.getX();
            double fz = target.getZ() - mc.player.getZ();
            mc.player.setYaw((float)(Math.toDegrees(Math.atan2(fz, fx)) - 90));
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
