package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.EntityUtil;
import java.util.HashSet;
import java.util.Set;
import java.util.Random;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.Hand;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public class CrystalAura extends Module {
    private final SliderSetting placeRange = addSlider("Place Range", 4.5, 1.0, 6.0);
    private final SliderSetting breakRange = addSlider("Break Range", 4.5, 1.0, 6.0);
    private final SliderSetting targetRange = addSlider("Target Range", 5.0, 1.0, 8.0);
    private final SliderSetting minDamage = addSlider("Min Damage", 6.0, 0.0, 20.0);
    private final SliderSetting maxSelfDamage = addSlider("Max Self Damage", 4.0, 0.0, 20.0);
    private final SliderSetting delay = addSlider("Delay", 3.0, 1.0, 20.0);
    private final BooleanSetting antiSelf = addBool("AntiSelf", true);
    private final BooleanSetting protectLoot = addBool("ProtectLoot", true);
    private final BooleanSetting randomize = addBool("Randomize Timing", true);
    private final Set<BlockPos> ownPlacements = new HashSet<>();
    private final Random rng = new Random();
    private int placeCd;
    private int breakCd;

    public CrystalAura() { super("Crystal Aura", "Auto-places and explodes end crystals. Never ghosts own.", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onEnable() {
        ownPlacements.clear();
        placeCd = 0;
        breakCd = 0;
    }

    @Override protected void onDisable() {
        ownPlacements.clear();
    }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (placeCd > 0) placeCd--;
        if (breakCd > 0) breakCd--;
        ownPlacements.removeIf(pos -> !(mc.world.getBlockState(pos).isOf(Blocks.OBSIDIAN)
            || mc.world.getBlockState(pos).isOf(Blocks.BEDROCK)));

        if (breakCd == 0) {
            EndCrystalEntity best = null;
            double bestDist = Double.MAX_VALUE;
            for (var entity : mc.world.getEntities()) {
                if (!(entity instanceof EndCrystalEntity crystal)) continue;
                double distance = crystal.squaredDistanceTo(mc.player);
                if (distance > breakRange.getValue() * breakRange.getValue()) continue;
                if (antiSelf.isEnabled() && ownPlacements.contains(crystal.getBlockPos().down())) continue;
                if (distance < bestDist) {
                    bestDist = distance;
                    best = crystal;
                }
            }
            if (best != null) {
                face(best.getX(), best.getY(), best.getZ());
                mc.interactionManager.attackEntity(mc.player, best);
                mc.player.swingHand(Hand.MAIN_HAND);
                breakCd = delay.getInt() + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                return;
            }
        }

        BlockPos target = findTargetBlock();
        if (target != null && placeCd == 0) {
            int crystalSlot = findHotbarItem(Items.END_CRYSTAL);
            if (crystalSlot >= 0) {
                mc.player.getInventory().setSelectedSlot(crystalSlot);
                BlockPos crystalPos = target.up();
                face(crystalPos.getX() + 0.5, crystalPos.getY() + 0.5, crystalPos.getZ() + 0.5);
                BlockHitResult bhr = new BlockHitResult(
                    Vec3d.ofCenter(crystalPos),
                    Direction.UP,
                    target,
                    false);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
                mc.player.swingHand(Hand.MAIN_HAND);
                ownPlacements.add(target.toImmutable());
                placeCd = delay.getInt() + (randomize.isEnabled() ? rng.nextInt(2) : 0);
            }
        }
    }

    private BlockPos findTargetBlock() {
        BlockPos feet = mc.player.getBlockPos();
        int radius = (int) Math.ceil(placeRange.getValue());
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        boolean enemyNearby = false;
        for (Entity entity : mc.world.getEntities()) {
            if (entity != mc.player && entity instanceof LivingEntity
                && entity.distanceTo(mc.player) <= targetRange.getValue()) {
                enemyNearby = true;
                break;
            }
        }
        for (int x = -radius; x <= radius; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos base = feet.add(x, y, z);
                    BlockPos crystalPos = base.up();
                    if (!(mc.world.getBlockState(base).isOf(Blocks.OBSIDIAN)
                            || mc.world.getBlockState(base).isOf(Blocks.BEDROCK))
                        || !mc.world.getBlockState(crystalPos).isAir()
                        || ownPlacements.contains(base)
                        || mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(crystalPos)) > placeRange.getValue()
                        || isOccupied(crystalPos)
                        || !isSafe(base)) continue;

                    Vec3d explosionPos = Vec3d.ofCenter(crystalPos);
                    double selfDamage = estimateDamage(explosionPos, mc.player);
                    if (selfDamage > maxSelfDamage.getValue()) continue;
                    if (enemyNearby) {
                        double targetDamage = 0.0;
                        for (Entity entity : mc.world.getEntities()) {
                            if (entity == mc.player || !(entity instanceof LivingEntity living)) continue;
                            if (living.distanceTo(mc.player) > targetRange.getValue()) continue;
                            targetDamage = Math.max(targetDamage, estimateDamage(explosionPos, living));
                        }
                        if (targetDamage < minDamage.getValue()) continue;
                    }
                    double score = mc.player.squaredDistanceTo(Vec3d.ofCenter(crystalPos));
                    if (score < bestScore) {
                        bestScore = score;
                        best = base.toImmutable();
                    }
                }
            }
        }
        return best;
    }

    private boolean isOccupied(BlockPos crystalPos) {
        for (var entity : mc.world.getEntities()) {
            BlockPos occupiedPos = entity.getBlockPos();
            if (occupiedPos.equals(crystalPos) || occupiedPos.equals(crystalPos.up())) return true;
        }
        return false;
    }

    private void face(double x, double y, double z) {
        double dx = x - mc.player.getX();
        double dy = y - mc.player.getEyeY();
        double dz = z - mc.player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        mc.player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        mc.player.setPitch((float) (-Math.toDegrees(Math.atan2(dy, horizontal))));
    }

    private double estimateDamage(Vec3d explosionPos, LivingEntity entity) {
        double distance = entity.getEntityPos().distanceTo(explosionPos);
        int armorPieces = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            if (!entity.getEquippedStack(slot).isEmpty()) armorPieces++;
        }
        double armorFactor = 1.0 - Math.min(0.8, armorPieces * 0.12);
        return 12.0 * (1.0 - distance / 12.0) * armorFactor;
    }

    private boolean isSafe(BlockPos pos) {
        Vec3d center = Vec3d.ofCenter(pos);
        if (protectLoot.isEnabled()) {
            for (var entity : mc.world.getEntities()) {
                if (entity instanceof ItemEntity && entity.getEntityPos().squaredDistanceTo(center) <= 16.0) return false;
            }
            for (BlockPos nearby : BlockPos.iterate(pos.add(-4, -4, -4), pos.add(4, 4, 4))) {
                if (Vec3d.ofCenter(nearby).squaredDistanceTo(center) > 16.0) continue;
                var block = mc.world.getBlockState(nearby).getBlock();
                if (block instanceof ChestBlock || block instanceof EnderChestBlock
                    || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock) return false;
            }
        }

        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    var state = mc.world.getBlockState(pos.add(x, y, z));
                    if (!state.isAir() && !state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return false;
                }
            }
        }
        return true;
    }

    private int findHotbarItem(net.minecraft.item.Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (mc.player.getInventory().getStack(slot).getItem() == item) return slot;
        }
        return -1;
    }

    @Override public Grade getGrade() { return Grade.S; }
}
