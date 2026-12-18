package dev.crisp.module.impl.explore;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.NotificationManager;
import dev.crisp.util.WaypointManager;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.HashSet;
import java.util.Set;

public class BaseFinder extends Module {
    private final SliderSetting range = addSlider("Range", 128, 16, 512);
    private final SliderSetting threshold = addSlider("Score Threshold", 16, 1, 64);
    private final BooleanSetting autoWaypoint = addBool("Auto Waypoint", true);
    private final Set<ChunkPos> scanned = new HashSet<>();

    public BaseFinder() {
        super("Base Finder", "Scores loaded chunks for player base signatures", Category.EXPLORE);
    }

    @Override protected void onEnable() { scanned.clear(); }
    @Override protected void onDisable() { scanned.clear(); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null) return;
        int radius = (int) Math.ceil(range.getValue() / 16.0);
        ChunkPos playerChunk = mc.player.getChunkPos();
        int scans = 0;
        for (int dx = -radius; dx <= radius && scans < 64; dx++) {
            for (int dz = -radius; dz <= radius && scans < 64; dz++) {
                ChunkPos pos = new ChunkPos(playerChunk.x + dx, playerChunk.z + dz);
                if (scanned.contains(pos)) continue;
                WorldChunk chunk = mc.world.getChunkManager().getChunk(pos.x, pos.z, net.minecraft.world.chunk.ChunkStatus.FULL, false);
                if (chunk == null || chunk.isEmpty()) continue;
                scanned.add(pos);
                scans++;
                int score = scoreChunk(chunk, pos);
                if (score >= threshold.getInt()) {
                    int x = pos.getStartX() + 8;
                    int z = pos.getStartZ() + 8;
                    NotificationManager.push("BaseFinder", "Base at " + x + "," + z + " (score " + score + ")");
                    if (autoWaypoint.isEnabled()) WaypointManager.add("Base " + score, x, mc.player.getBlockY(), z);
                }
            }
        }
    }

    private int scoreChunk(WorldChunk chunk, ChunkPos pos) {
        int score = 0;
        for (int x = 0; x < 16; x++) {
            for (int y = mc.world.getBottomY(); y < mc.world.getTopYInclusive(); y++) {
                for (int z = 0; z < 16; z++) {
                    Block block = chunk.getBlockState(new BlockPos(pos.getStartX() + x, y, pos.getStartZ() + z)).getBlock();
                    if (block == Blocks.CHEST || block == Blocks.BARREL || block == Blocks.ENDER_CHEST
                        || block instanceof ShulkerBoxBlock) score += 2;
                    if (block == Blocks.FURNACE || block == Blocks.CRAFTING_TABLE
                        || block == Blocks.ENCHANTING_TABLE || block == Blocks.ANVIL
                        || block == Blocks.CHIPPED_ANVIL || block == Blocks.DAMAGED_ANVIL) score++;
                    if (block instanceof BedBlock) score += 2;
                }
            }
        }
        return score;
    }

    @Override public Grade getGrade() { return Grade.S; }
}
