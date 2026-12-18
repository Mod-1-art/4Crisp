package dev.crisp.module.impl.explore;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import java.util.*;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.ChestBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.block.entity.ChestBlockEntity;

/**
 * Auto Sell — detects which single item type dominates nearby storage chests
 * (i.e. "what farm is this"), then, once your inventory is full and you're
 * holding a sell axe, walks to and breaks only the chests holding that same
 * item type to deposit/sell its contents.
 *
 * Detection: scans nearby chests, tallies item counts by Item type, and the
 * type with the clear majority (configurable threshold) is treated as "the
 * farm's item" — e.g. if 90% of chest contents are Sea Pickle, only Sea
 * Pickle chests get broken; other chests (fuel, tools, whatever) are left
 * alone even if they're nearby.
 *
 * "Sell axe" is any axe the user has named/enchanted as their selling tool —
 * since there's no built-in concept of a "sell axe" in vanilla Minecraft,
 * this checks for a configurable item name match (set via settings) so it
 * works with whatever your server's shop/sell-wand plugin actually uses.
 */
public class AutoSell extends Module {

    private final SliderSetting  scanRadius     = addSlider("Scan Radius", 8, 2, 20);
    private final SliderSetting  dominanceThresh= addSlider("Dominance %", 70, 50, 100);
    private final BooleanSetting afkMode        = addBool("Full AFK", true);
    private final SliderSetting  checkInterval  = addSlider("Check Interval (s)", 5, 1, 30);
    private final BooleanSetting notifyOnDetect = addBool("Notify on Farm Detect", true);

    private Item detectedFarmItem = null;
    private final Map<BlockPos, Boolean> matchingChests = new HashMap<>(); // true = confirmed matches farm item
    private long lastScan = 0;
    private long lastBreak = 0;

    public AutoSell() {
        super("Auto Sell",
            "Detects farm type from chest contents, sells matching chests with a sell axe when inventory is full",
            Category.EXPLORE);
    }

    @Override protected void onDisable() {
        detectedFarmItem = null;
        matchingChests.clear();
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> tick());
    }

    private void tick() {
        if (mc.player == null || mc.world == null) return;
        long now = System.currentTimeMillis();

        // Periodic re-scan to detect/confirm the farm's item type
        if (now - lastScan >= checkInterval.getValue() * 1000L) {
            scanForFarmType();
            lastScan = now;
        }

        if (detectedFarmItem == null) return;

        // Only act when inventory is full and a sell axe is equipped
        if (!isInventoryFull()) return;
        if (!isHoldingSellAxe()) return;

        if (now - lastBreak < 500) return;

        // Find the nearest matching chest and break it
        BlockPos target = findNearestMatchingChest();
        if (target == null) return;

        if (afkMode.isEnabled()) {
            navigateToward(target);
        }

        if (mc.player.getBlockPos().isWithinDistance(target, 4.5)) {
            breakChest(target);
            lastBreak = now;
        }
    }

    /**
     * Scans all chests within scanRadius, tallies item counts by Item type,
     * and sets detectedFarmItem if one type clearly dominates (>= threshold%).
     */
    private void scanForFarmType() {
        if (mc.world == null || mc.player == null) return;
        BlockPos origin = mc.player.getBlockPos();
        int r = scanRadius.getInt();
        Map<Item, Integer> itemCounts = new HashMap<>();
        int totalItems = 0;
        matchingChests.clear();

        List<BlockPos> chestPositions = new ArrayList<>();
        for (int x = -r; x <= r; x++) for (int y = -8; y <= 8; y++) for (int z = -r; z <= r; z++) {
            BlockPos pos = origin.add(x, y, z);
            if (mc.world.getBlockState(pos).getBlock() instanceof ChestBlock) {
                chestPositions.add(pos);
                var be = mc.world.getBlockEntity(pos);
                if (be instanceof ChestBlockEntity chest) {
                    // CORRECTION: an earlier fix here wrongly assumed Fabric's own
                    // wiki tutorial page described 1.21.11's real API (it said
                    // Inventory→Container, size()→getContainerSize()). Checking the
                    // EXACT yarn-1.21.11+build.4 Javadoc for ChestBlockEntity itself
                    // shows size()/getStack() are still correct — the wiki page was
                    // either describing a different/future version or was simply
                    // wrong for this exact build. Reverted to the real, confirmed API.
                    for (int i = 0; i < chest.size(); i++) {
                        ItemStack stack = chest.getStack(i);
                        if (!stack.isEmpty()) {
                            itemCounts.merge(stack.getItem(), stack.getCount(), Integer::sum);
                            totalItems += stack.getCount();
                        }
                    }
                }
            }
        }

        if (totalItems == 0 || itemCounts.isEmpty()) return;

        // Find the dominant item
        Item topItem = null;
        int topCount = 0;
        for (var entry : itemCounts.entrySet()) {
            if (entry.getValue() > topCount) { topItem = entry.getKey(); topCount = entry.getValue(); }
        }

        double dominance = (double) topCount / totalItems * 100;
        if (dominance >= dominanceThresh.getValue()) {
            boolean changed = detectedFarmItem != topItem;
            detectedFarmItem = topItem;

            // Mark which chests actually contain the dominant item
            for (BlockPos pos : chestPositions) {
                var be = mc.world.getBlockEntity(pos);
                if (be instanceof ChestBlockEntity chest) {
                    boolean hasItem = false;
                    for (int i = 0; i < chest.size(); i++) {
                        if (chest.getStack(i).getItem() == topItem) { hasItem = true; break; }
                    }
                    if (hasItem) matchingChests.put(pos, true);
                }
            }

            if (changed && notifyOnDetect.isEnabled()) {
                FourCrispClient.LOGGER.info("[AutoSell] Farm detected: {} ({:.0f}% dominance, {} matching chests)",
                    topItem.getTranslationKey(), dominance, matchingChests.size());
            }
        }
    }

    private boolean isInventoryFull() {
        if (mc.player == null) return false;
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).isEmpty()) return false;
        }
        return true;
    }

    /**
     * "Sell axe" detection: since vanilla has no built-in concept of this,
     * we check the held item's custom name for "sell" (case-insensitive) —
     * matches how most server shop/sell-wand plugins name their tools.
     * If your server's sell tool is named differently, this won't match;
     * the logic is isolated here so it's a one-line change to adjust.
     */
    private boolean isHoldingSellAxe() {
        if (mc.player == null) return false;
        ItemStack held = mc.player.getMainHandStack();
        if (!isAxe(held.getItem())) return false;
        if (held.getName() == null) return false;
        return held.getName().getString().toLowerCase().contains("sell");
    }

    private boolean isAxe(Item item) {
        return item == Items.NETHERITE_AXE || item == Items.DIAMOND_AXE || item == Items.IRON_AXE ||
               item == Items.GOLDEN_AXE || item == Items.STONE_AXE || item == Items.WOODEN_AXE;
    }

    private BlockPos findNearestMatchingChest() {
        if (mc.player == null) return null;
        BlockPos playerPos = mc.player.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (BlockPos pos : matchingChests.keySet()) {
            double dist = playerPos.getSquaredDistance(pos);
            if (dist < nearestDist) { nearestDist = dist; nearest = pos; }
        }
        return nearest;
    }

    private void navigateToward(BlockPos target) {
        if (mc.player == null) return;
        double dx = target.getX() - mc.player.getX();
        double dz = target.getZ() - mc.player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1) return;
        mc.player.setYaw((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90));
        mc.player.addVelocity(dx / len * 0.18, 0, dz / len * 0.18);
        if (mc.player.isOnGround() || mc.player.horizontalCollision) mc.player.jump();
    }

    /**
     * Breaks the chest to "sell" its contents — on servers where sell axes
     * work by breaking the block (common for auto-sell chest plugins), this
     * is the full interaction. The chest contents are handled server-side by
     * whatever sell-axe plugin the server runs; this just performs the break.
     */
    private void breakChest(BlockPos pos) {
        if (mc.getNetworkHandler() == null) return;
        mc.getNetworkHandler().sendPacket(new net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket(
            net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action.START_DESTROY_BLOCK,
            pos, Direction.UP, 0));
        mc.getNetworkHandler().sendPacket(new net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket(
            net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK,
            pos, Direction.UP, 0));
        matchingChests.remove(pos);
        FourCrispClient.LOGGER.info("[AutoSell] Broke chest at {} to sell {}", pos, detectedFarmItem.getTranslationKey());
    }

    public Item getDetectedFarmItem() { return detectedFarmItem; }
    public int getMatchingChestCount() { return matchingChests.size(); }

    @Override public Grade getGrade() { return Grade.A; }
}
