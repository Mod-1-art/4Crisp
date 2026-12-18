package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.RotationUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Iterator;
import java.util.Random;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;

public class AnchorAura extends Module {
    private final SliderSetting placeRange = addSlider("Place Range", 4.5, 1.0, 6.0);
    private final SliderSetting delay = addSlider("Delay", 3.0, 1.0, 20.0);
    private final SliderSetting minSelfDistance = addSlider("Min Self Distance", 3.0, 0.0, 6.0);
    private final SliderSetting maxSelfDamage = addSlider("Max Self Damage", 4.0, 0.0, 20.0);
    private final BooleanSetting randomize = addBool("Randomize Timing", true);
    private final Map<BlockPos, Integer> anchors = new HashMap<>();
    private final Random rng = new Random();
    private int placeCd;
    private int breakCd;

    public AnchorAura() { super("Anchor Aura", "Auto-places and detonates respawn anchors. Never self-ghosts.", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) { bus.subscribe(EventTick.class, e -> onTick()); }

    @Override protected void onEnable() {
        anchors.clear();
        placeCd = 0;
        breakCd = 0;
    }

    @Override protected void onDisable() { anchors.clear(); }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (placeCd > 0) placeCd--;
        if (breakCd > 0) breakCd--;

        if (breakCd == 0) {
            for (Iterator<Map.Entry<BlockPos, Integer>> it = anchors.entrySet().iterator(); it.hasNext();) {
                Map.Entry<BlockPos, Integer> entry = it.next();
                if (entry.getValue() != 1) continue;
                BlockPos pos = entry.getKey();
                if (!mc.world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) {
                    it.remove();
                    continue;
                }
                if (!isSafe(pos)) {
                    it.remove();
                    continue;
                }
                face(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
                mc.player.swingHand(Hand.MAIN_HAND);
                it.remove();
                breakCd = delay.getInt() + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                return;
            }
        }

        if (placeCd == 0) {
            for (Map.Entry<BlockPos, Integer> entry : anchors.entrySet()) {
                BlockPos pos = entry.getKey();
                if (entry.getValue() != 0) continue;
                if (!mc.world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) {
                    anchors.remove(pos);
                    break;
                }
                int glowstoneSlot = findHotbarItem(Items.GLOWSTONE);
                if (glowstoneSlot < 0) return;
                interactWithItem(pos, glowstoneSlot);
                entry.setValue(1);
                placeCd = delay.getInt() + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                return;
            }
        }

        if (placeCd != 0) return;
        int anchorSlot = findHotbarItem(Items.RESPAWN_ANCHOR);
        if (anchorSlot < 0) return;
        BlockPos best = findTargetBlock();
        if (best != null) {
            mc.player.getInventory().setSelectedSlot(anchorSlot);
            face(best.getX() + 0.5, best.getY() + 1.0, best.getZ() + 0.5);
            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                new BlockHitResult(new Vec3d(best.getX() + 0.5, best.getY() + 1.0, best.getZ() + 0.5), Direction.UP, best, false));
            mc.player.swingHand(Hand.MAIN_HAND);
            anchors.put(best.up().toImmutable(), 0);
            placeCd = delay.getInt() + (randomize.isEnabled() ? rng.nextInt(2) : 0);
        }
    }

    private BlockPos findTargetBlock() {
        BlockPos feet = mc.player.getBlockPos();
        int radius = (int) Math.ceil(placeRange.getValue());
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos support = feet.add(x, y, z);
                    BlockPos placePos = support.up();
                    if (!mc.world.getBlockState(support).isOf(Blocks.OBSIDIAN)
                        && !mc.world.getBlockState(support).isOf(Blocks.BEDROCK)) continue;
                    if (!mc.world.getBlockState(placePos).isAir()) continue;
                    if (mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(placePos)) > placeRange.getValue()) continue;
                    if (mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(placePos)) < minSelfDistance.getValue()) continue;
                    if (!isSafe(placePos)) continue;
                    double selfDamage = 21.0 * (1.0 - Math.min(12.0, mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(placePos))) / 12.0);
                    if (selfDamage > maxSelfDamage.getValue()) continue;
                    double score = mc.player.squaredDistanceTo(Vec3d.ofCenter(placePos));
                    if (score < bestScore) {
                        bestScore = score;
                        best = support.toImmutable();
                    }
                }
            }
        }
        return best;
    }

    private int findHotbarItem(net.minecraft.item.Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (mc.player.getInventory().getStack(slot).getItem() == item) return slot;
        }
        return -1;
    }

    private void interactWithItem(BlockPos pos, int hotbarSlot) {
        mc.player.getInventory().setSelectedSlot(hotbarSlot);
        face(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
            new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
    }

    private void face(double x, double y, double z) {
        double dx = x - mc.player.getX();
        double dy = y - mc.player.getEyeY();
        double dz = z - mc.player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        mc.player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        mc.player.setPitch((float) (-Math.toDegrees(Math.atan2(dy, horizontal))));
    }

    private boolean isSafe(BlockPos pos) {
        Vec3d center = Vec3d.ofCenter(pos);
        for (var entity : mc.world.getEntities()) {
            if (entity instanceof ItemEntity && entity.getEntityPos().squaredDistanceTo(center) <= 16.0) return false;
        }

        BlockPos min = pos.add(-4, -4, -4);
        BlockPos max = pos.add(4, 4, 4);
        for (BlockPos nearby : BlockPos.iterate(min, max)) {
            Vec3d blockCenter = Vec3d.ofCenter(nearby);
            if (blockCenter.squaredDistanceTo(center) > 16.0) continue;
            var block = mc.world.getBlockState(nearby).getBlock();
            if (block instanceof ChestBlock || block instanceof EnderChestBlock
                || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock) return false;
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

    @Override public Grade getGrade() { return Grade.S; }
}
