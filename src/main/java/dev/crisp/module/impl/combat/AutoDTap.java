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
 * Auto D-Tap — rewritten for the real 1.21.11 Spear (was previously
 * built on the old Trident throw-then-mace-swap pattern, which is no
 * longer how this combo works since Spears are a distinct melee item).
 *
 * New mechanic (verified from Mojang's 1.21.11 patch notes + community
 * data-mining of the kinetic_weapon component):
 *   A real "D-Tap" with the new Spear is: close distance fast enough to
 *   trigger the CHARGE attack (speed-gated — see SpearSuite doc comment
 *   for exact per-tier thresholds), which deals bonus damage + knockback +
 *   a chance to dismount, then IMMEDIATELY swap to Mace for a follow-up
 *   smash while the target is still staggered from the charge knockback.
 *
 * Sequence:
 *   1. CHARGE phase — sprint toward target until closing speed crosses
 *      the tier's min_speed threshold, then attack (server reads velocity
 *      via kinetic_weapon on hit — no separate "charge button", the speed
 *      check happens automatically on the attack packet).
 *   2. SWAP phase — switch hotbar slot to Mace immediately after the
 *      charge connects (target is now in knockback/stagger window).
 *   3. SMASH phase — mace hit while target is still airborne/staggered
 *      from the spear charge knockback, for the double-pop potential.
 */
public class AutoDTap extends Module {

    private final SliderSetting  swapDelayMs = addSlider("Swap Delay ms", 80, 0, 300);
    private final SliderSetting  chargeSpeed = addSlider("Min Charge Speed", 6.0, 1.0, 15.0);
    private final BooleanSetting autoRearm   = addBool("Auto Re-Arm", true);

    private static final Item[] SPEAR_ITEMS = {
        Items.WOODEN_SPEAR, Items.STONE_SPEAR, Items.COPPER_SPEAR,
        Items.IRON_SPEAR, Items.GOLDEN_SPEAR, Items.DIAMOND_SPEAR, Items.NETHERITE_SPEAR
    };

    private enum Phase { IDLE, CHARGING, SWAPPING, SMASHING, COOLDOWN }
    private Phase phase = Phase.IDLE;
    private long  phaseStart = 0;

    public AutoDTap() {
        super("Auto D-Tap",
            "Closes to charge-speed threshold with Spear, hits, then instantly swaps to Mace for a staggered follow-up smash",
            Category.COMBAT);
    }

    @Override protected void onDisable() { phase = Phase.IDLE; }

    @Override protected void onTick() {} // using onSubscribe instead

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> tick());
    }

    private void tick() {
        if (mc.player == null || mc.world == null) return;
        PlayerEntity target = EntityUtil.getNearestPlayer(6.0);
        if (target == null) { phase = Phase.IDLE; return; }

        float[] rots = RotationUtil.getRotations(target);
        mc.player.setYaw(rots[0]);
        mc.player.setPitch(rots[1]);
        long now = System.currentTimeMillis();

        switch (phase) {
            case IDLE -> {
                int spearSlot = findItem(SPEAR_ITEMS);
                if (spearSlot < 0) return;
                mc.player.getInventory().setSelectedSlot(spearSlot);
                mc.player.setSprinting(true);
                phase = Phase.CHARGING;
                phaseStart = now;
            }

            case CHARGING -> {
                double dist = mc.player.distanceTo(target);
                if (dist < 2.0) { phase = Phase.IDLE; return; } // spear deals no dmg under 2 blocks

                // Drive toward target to build closing speed for the charge gate
                double dx = target.getX() - mc.player.getX();
                double dz = target.getZ() - mc.player.getZ();
                double len = Math.sqrt(dx * dx + dz * dz);
                if (len > 0.1) mc.player.addVelocity(dx / len * 0.22, 0, dz / len * 0.22);

                double closingSpeed = computeClosingSpeed(target);
                boolean inChargeRange = dist <= 4.5; // survival max reach

                if (inChargeRange && closingSpeed >= chargeSpeed.getValue()) {
                    mc.interactionManager.attackEntity(mc.player, target);
                    mc.player.swingHand(Hand.MAIN_HAND);
                    phase = Phase.SWAPPING;
                    phaseStart = now;
                } else if (now - phaseStart > 2000) {
                    // Timed out trying to build speed — abandon this cycle
                    phase = Phase.COOLDOWN;
                    phaseStart = now;
                }
            }

            case SWAPPING -> {
                if (now - phaseStart < swapDelayMs.getInt()) return;
                int maceSlot = findItem(new Item[]{net.minecraft.item.Items.MACE});
                if (maceSlot < 0) { phase = Phase.COOLDOWN; phaseStart = now; return; }
                mc.player.getInventory().setSelectedSlot(maceSlot);
                phase = Phase.SMASHING;
                phaseStart = now;
            }

            case SMASHING -> {
                // Hit while target is still in the charge-knockback stagger window
                mc.interactionManager.attackEntity(mc.player, target);
                mc.player.swingHand(Hand.MAIN_HAND);
                phase = Phase.COOLDOWN;
                phaseStart = now;
            }

            case COOLDOWN -> {
                if (now - phaseStart >= 800) {
                    phase = autoRearm.isEnabled() ? Phase.IDLE : Phase.IDLE;
                }
            }
        }
    }

    private double computeClosingSpeed(PlayerEntity target) {
        if (mc.player == null) return 0;
        var vel = mc.player.getVelocity();
        double dx = target.getX() - mc.player.getX();
        double dz = target.getZ() - mc.player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.001) return 0;
        double dirX = dx / len, dirZ = dz / len;
        return Math.max(0, (vel.x * dirX + vel.z * dirZ) * 20.0);
    }

    private int findItem(Item[] items) {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            for (Item item : items) if (stack.getItem() == item) return i;
        }
        return -1;
    }

    @Override public Grade getGrade() { return Grade.S; }
}
