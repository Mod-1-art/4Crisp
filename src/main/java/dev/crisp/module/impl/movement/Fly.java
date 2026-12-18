package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

public class Fly extends Module {
    private final ModeSetting mode = addMode("Mode", new String[]{"VANILLA", "PACKET", "CREATIVE"}, "VANILLA");
    private final SliderSetting speed = addSlider("Speed", 0.2, 0.1, 2.0);
    private final SliderSetting vertical = addSlider("Vertical", 0.3, 0.1, 1.5);
    private final BooleanSetting hoverOnIdle = addBool("Hover on Idle", true);
    private int tickCounter;

    public Fly() { super("Fly", "Multiple flight modes — Vanilla, Packet, Creative", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            tickCounter++;
            var input = mc.player.input.playerInput;
            double forward = (input.forward() ? 1.0 : 0.0) - (input.backward() ? 1.0 : 0.0);
            double sideways = (input.right() ? 1.0 : 0.0) - (input.left() ? 1.0 : 0.0);
            double length = Math.sqrt(forward * forward + sideways * sideways);
            if (length > 1.0) { forward /= length; sideways /= length; }
            double yaw = Math.toRadians(mc.player.getYaw());
            double worldX = -Math.sin(yaw) * forward + Math.cos(yaw) * sideways;
            double worldZ = Math.cos(yaw) * forward + Math.sin(yaw) * sideways;
            double horizontalSpeed = Math.min(0.3, speed.getValue());
            double verticalSpeed = 0.0;
            if (input.jump()) verticalSpeed = vertical.getValue();
            else if (input.sneak()) verticalSpeed = -vertical.getValue();
            else if (!hoverOnIdle.isEnabled()) verticalSpeed = mc.player.getVelocity().y;

            switch (mode.getValue()) {
                case "VANILLA" -> {
                    if (!mc.player.isCreative() && !mc.player.isSpectator()) {
                        mc.player.getAbilities().allowFlying = false;
                        mc.player.getAbilities().flying = false;
                    }
                    if (mc.player.getVelocity().y < 0 && !input.jump() && !input.sneak()) {
                        verticalSpeed = 0.05;
                        mc.player.fallDistance = 0;
                    }
                    mc.player.setVelocity(worldX * horizontalSpeed, verticalSpeed, worldZ * horizontalSpeed);
                }
                case "PACKET" -> {
                    mc.player.setVelocity(worldX * horizontalSpeed, verticalSpeed, worldZ * horizontalSpeed);
                    mc.player.fallDistance = 0;
                    if ((tickCounter & 1) == 0 && mc.player.networkHandler != null) {
                        mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                            mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, mc.player.horizontalCollision));
                    }
                }
                case "CREATIVE" -> {
                    mc.player.getAbilities().allowFlying = true;
                    mc.player.getAbilities().flying = true;
                    mc.player.setVelocity(worldX * horizontalSpeed, verticalSpeed, worldZ * horizontalSpeed);
                }
            }
        });
    }

    @Override protected void onDisable() {
        if (mc.player == null) return;
        if (!mc.player.isCreative() && !mc.player.isSpectator()) {
            mc.player.getAbilities().allowFlying = false;
            mc.player.getAbilities().flying = false;
        }
    }

    @Override public Grade getGrade() { return Grade.S; }
}
