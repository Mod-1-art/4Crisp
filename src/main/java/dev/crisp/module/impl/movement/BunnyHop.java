package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;

public class BunnyHop extends Module {
    private final BooleanSetting autoStrafe = addBool("Auto Strafe", true);

    public BunnyHop() { super("Bunny Hop", "Auto-jumps every time you land for fast ground movement", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (mc.player.isOnGround()) {
                // 1.21.11 replaced the old float movementForward/movementSideways
                // fields with a PlayerInput record (boolean press-state accessors).
                var in = mc.player.input.playerInput;
                boolean moving = in.forward() || in.backward() || in.left() || in.right();
                if (moving) mc.player.jump();
                if (autoStrafe.isEnabled()) {
                    double yaw = Math.toRadians(mc.player.getYaw());
                    mc.player.addVelocity(-Math.sin(yaw) * 0.1, 0, Math.cos(yaw) * 0.1);
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
