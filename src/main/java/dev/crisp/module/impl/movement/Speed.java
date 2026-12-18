package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;

public class Speed extends Module {
    private final ModeSetting mode = addMode("Mode", new String[]{"VANILLA", "BUNNY", "STRIDER"}, "VANILLA");
    private final SliderSetting speed = addSlider("Speed", 0.2, 0.1, 0.4);
    private final BooleanSetting bunnyHop = addBool("Bunny Hop", false);

    public Speed() { super("Speed", "Increases movement speed with multiple bypass modes", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            var input = mc.player.input.playerInput;
            double forward = (input.forward() ? 1.0 : 0.0) - (input.backward() ? 1.0 : 0.0);
            double sideways = (input.right() ? 1.0 : 0.0) - (input.left() ? 1.0 : 0.0);
            double length = Math.sqrt(forward * forward + sideways * sideways);
            if (length == 0.0) {
                mc.options.jumpKey.setPressed(false);
                if (mode.is("VANILLA")) mc.player.setVelocity(0.0, mc.player.getVelocity().y, 0.0);
                return;
            }
            if (length > 1.0) { forward /= length; sideways /= length; }
            double yaw = Math.toRadians(mc.player.getYaw());
            double worldX = -Math.sin(yaw) * forward + Math.cos(yaw) * sideways;
            double worldZ = Math.cos(yaw) * forward + Math.sin(yaw) * sideways;

            switch (mode.getValue()) {
                case "VANILLA" -> {
                    double horizontalSpeed = Math.min(0.4, mc.player.isOnGround() ? speed.getValue() : 0.1);
                    applyCappedVelocity(worldX * horizontalSpeed, worldZ * horizontalSpeed);
                }
                case "BUNNY" -> {
                    if (bunnyHop.isEnabled() && mc.player.isOnGround()) {
                        mc.options.jumpKey.setPressed(true);
                        mc.player.jump();
                    } else {
                        mc.options.jumpKey.setPressed(false);
                    }
                    applyCappedVelocity(worldX * 0.25, worldZ * 0.25);
                }
                case "STRIDER" -> {
                    mc.options.jumpKey.setPressed(false);
                    if (mc.player.isTouchingWater()) applyCappedVelocity(worldX * speed.getValue(), worldZ * speed.getValue());
                }
            }
        });
    }

    @Override protected void onDisable() {
        if (mc.options != null) mc.options.jumpKey.setPressed(false);
        if (mc.player != null) mc.player.getAbilities().setWalkSpeed(0.1f);
    }

    private void applyCappedVelocity(double x, double z) {
        double magnitude = Math.sqrt(x * x + z * z);
        if (magnitude > 0.4) { x *= 0.4 / magnitude; z *= 0.4 / magnitude; }
        mc.player.setVelocity(x, mc.player.getVelocity().y, z);
    }

    @Override public Grade getGrade() { return Grade.S; }
}
