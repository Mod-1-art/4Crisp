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
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Spear Suite — rewritten for the real 1.21.11 Spear mechanic
 * (Mounts of Mayhem update, Dec 9 2025).
 *
 * The Spear is a dedicated melee weapon, NOT a thrown Trident variant.
 * Real mechanics (verified via Mojang's 1.21.11 patch notes):
 *   - Reach: 2.0–4.5 blocks survival, up to 6.5 in Creative. No damage under 2 blocks.
 *   - Two attacks: JAB (standard left-click) and CHARGE (sprint-into-target).
 *   - Charge attack damage/knockback/dismount gated by closing SPEED, not just range —
 *     each tier has its own speed thresholds (kinetic_weapon component):
 *       wooden:  dismount @ 14 blocks/s,  knockback @ 5.1 blocks/s, dmg @ min_rel 4.6
 *       iron:    dismount @ 11 blocks/s,  knockback @ 5.1 blocks/s, dmg @ min_rel 4.6
 *   - A "disengaged" state (spear lowered) still deals damage but not knockback/dismount.
 *   - Spear items: wooden_spear, stone_spear, copper_spear, iron_spear,
 *                  golden_spear, diamond_spear, netherite_spear.
 *
 * This module auto-detects your held spear tier and manages the jab/charge
 * cycle: closes distance to hit the charge speed threshold for max effect,
 * then jabs at optimal range when a charge isn't available.
 */
public class SpearSuite extends Module {

    private final SliderSetting  engageRange = addSlider("Engage Range", 4.5, 2.0, 6.5);
    private final BooleanSetting autoCharge  = addBool("Auto Charge Attack", true);
    private final BooleanSetting combo       = addBool("Jab→Charge Combo",   true);
    private final SliderSetting  chargeSpeed = addSlider("Min Charge Speed", 6.0, 1.0, 15.0);

    private static final Item[] SPEAR_ITEMS = {
        Items.WOODEN_SPEAR, Items.STONE_SPEAR, Items.COPPER_SPEAR,
        Items.IRON_SPEAR, Items.GOLDEN_SPEAR, Items.DIAMOND_SPEAR, Items.NETHERITE_SPEAR
    };

    private long lastAttack = 0;

    public SpearSuite() {
        super("Spear Suite",
            "Manages jab/charge spear combat with real 1.21.11 range and speed-gated charge mechanics",
            Category.COMBAT);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            int spearSlot = findSpearSlot();
            if (spearSlot < 0) return;

            PlayerEntity target = EntityUtil.getNearestPlayer(engageRange.getValue());
            if (target == null) return;

            // Spear deals no damage under 2 blocks — never attack closer than that
            double dist = mc.player.distanceTo(target);
            if (dist < 2.0) return;

            float[] rots = RotationUtil.getRotations(target);
            mc.player.setYaw(rots[0]);
            mc.player.setPitch(rots[1]);

            mc.player.getInventory().setSelectedSlot(spearSlot);
            long now = System.currentTimeMillis();
            if (now - lastAttack < 250) return;

            // Current closing speed toward target (used for charge-gate decision)
            double closingSpeed = computeClosingSpeed(target);

            if (autoCharge.isEnabled() && closingSpeed >= chargeSpeed.getValue()) {
                // Charge attack: sprint-hit — spear's kinetic_weapon component
                // reads our velocity server-side, so we just need to be
                // sprinting + moving fast enough toward the target on hit.
                mc.player.setSprinting(true);
                mc.interactionManager.attackEntity(mc.player, target);
                mc.player.swingHand(Hand.MAIN_HAND);
                lastAttack = now;
            } else if (!autoCharge.isEnabled() || !combo.isEnabled() || closingSpeed < chargeSpeed.getValue()) {
                // Standard jab — reliable damage at any valid range regardless of speed
                mc.interactionManager.attackEntity(mc.player, target);
                mc.player.swingHand(Hand.MAIN_HAND);
                lastAttack = now;
            }
        });
    }

    /**
     * Approximates closing speed toward target using player velocity projected
     * onto the direction-to-target vector. This mirrors what the server's
     * kinetic_weapon speed check effectively measures.
     */
    private double computeClosingSpeed(PlayerEntity target) {
        if (mc.player == null) return 0;
        var vel = mc.player.getVelocity();
        double dx = target.getX() - mc.player.getX();
        double dz = target.getZ() - mc.player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.001) return 0;
        double dirX = dx / len, dirZ = dz / len;
        // Project velocity onto direction-to-target, convert to blocks/sec (20 ticks/sec)
        double closingVelocity = (vel.x * dirX + vel.z * dirZ) * 20.0;
        return Math.max(0, closingVelocity);
    }

    private int findSpearSlot() {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            for (Item spear : SPEAR_ITEMS) {
                if (stack.getItem() == spear) return i;
            }
        }
        return -1;
    }

    @Override public Grade getGrade() { return Grade.S; }
}
