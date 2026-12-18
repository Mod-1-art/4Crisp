package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.EntityUtil;
import dev.crisp.util.RotationUtil;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;

/**
 * Auto Stun Slam
 * Detects target, auto-ascends to configured height above them,
 * times a gravity smash for maximum stun + totem pop chance,
 * then chains into follow-up mace hits on landing.
 */
public class AutoStunSlam extends Module {
    private final SliderSetting  ascendHeight  = addSlider("Ascend Height", 7.0, 3.0, 20.0);
    private final SliderSetting  slamDelayMs   = addSlider("Slam Delay ms", 50, 0, 300);
    private final BooleanSetting chainHitOnLand= addBool("Chain Hit On Land", true);
    private final BooleanSetting autoReAscend  = addBool("Auto Re-Ascend", true);
    private final BooleanSetting stunLockMode  = addBool("Stun Lock Mode", false);

    private enum Phase { IDLE, ASCENDING, FALLING, CHAIN_HIT, COOLDOWN }
    private Phase phase      = Phase.IDLE;
    private double targetY   = 0;
    private long   phaseTime = 0;
    private int    chainHits = 0;

    public AutoStunSlam() {
        super("Auto Stun Slam",
            "Ascends above target, times gravity smash for max stun + totem pop. Chains follow-up hits.",
            Category.COMBAT);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onDisable() { phase = Phase.IDLE; chainHits = 0; }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null) return;

        boolean hasMace = mc.player.getMainHandStack().getItem() == Items.MACE
                       || mc.player.getOffHandStack().getItem() == Items.MACE;
        if (!hasMace) return;

        PlayerEntity target = EntityUtil.getNearestPlayer(8.0);
        if (target == null) { phase = Phase.IDLE; return; }

        // Always track rotations toward target
        float[] rots = RotationUtil.getRotations(target);
        mc.player.setYaw(rots[0]);
        mc.player.setPitch(rots[1]);

        switch (phase) {
            case IDLE -> {
                if (!mc.player.isOnGround()) return;
                targetY = target.getY() + ascendHeight.getValue();
                phase   = Phase.ASCENDING;
                phaseTime = System.currentTimeMillis();
            }
            case ASCENDING -> {
                double currentY = mc.player.getY();
                if (currentY < targetY) {
                    // Packet-based upward movement
                    mc.player.addVelocity(0, 0.6, 0);
                } else {
                    phase = Phase.FALLING;
                    phaseTime = System.currentTimeMillis();
                }
            }
            case FALLING -> {
                // Wait for slam delay then attack on descent
                if (System.currentTimeMillis() - phaseTime >= slamDelayMs.getInt()) {
                    // Gravity slam — attack while falling
                    mc.interactionManager.attackEntity(mc.player, target);
                    mc.player.swingHand(Hand.MAIN_HAND);
                    chainHits = 0;
                    phase = Phase.CHAIN_HIT;
                    phaseTime = System.currentTimeMillis();
                }
            }
            case CHAIN_HIT -> {
                if (!chainHitOnLand.isEnabled()) { phase = Phase.COOLDOWN; phaseTime = System.currentTimeMillis(); return; }
                if (mc.player.isOnGround() || System.currentTimeMillis() - phaseTime > 200) {
                    int maxChain = stunLockMode.isEnabled() ? 4 : 2;
                    if (chainHits < maxChain) {
                        mc.interactionManager.attackEntity(mc.player, target);
                        mc.player.swingHand(Hand.MAIN_HAND);
                        chainHits++;
                        phaseTime = System.currentTimeMillis();
                    } else {
                        phase = Phase.COOLDOWN;
                        phaseTime = System.currentTimeMillis();
                    }
                }
            }
            case COOLDOWN -> {
                long cooldownMs = stunLockMode.isEnabled() ? 200 : 600;
                if (System.currentTimeMillis() - phaseTime >= cooldownMs) {
                    if (autoReAscend.isEnabled() && EntityUtil.getNearestPlayer(8.0) != null) {
                        phase = Phase.IDLE; // Re-trigger
                    } else {
                        phase = Phase.IDLE;
                    }
                }
            }
        }
    }

    @Override public Grade getGrade() { return Grade.S; }
}
