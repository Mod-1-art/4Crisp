package dev.crisp.module.impl.explore;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.NotificationManager;
import dev.crisp.util.WaypointManager;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.HashSet;
import java.util.Set;

public class FarmFinder extends Module {
    private final SliderSetting range = addSlider("Range", 128, 16, 512);
    private final SliderSetting threshold = addSlider("Score Threshold", 6, 1, 64);
    private final BooleanSetting autoWaypoint = addBool("Auto Waypoint", true);
    private final Set<ChunkPos> scanned = new HashSet<>();

    public FarmFinder() {
        super("Farm Finder", "Finds crop farms and water layouts", Category.EXPLORE);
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
                    NotificationManager.push("FarmFinder", "Farm at " + x + "," + z + " (score " + score + ")");
                    if (autoWaypoint.isEnabled()) WaypointManager.add("Farm " + score, x, mc.player.getBlockY(), z);
                }
            }
        }
    }

    private int scoreChunk(WorldChunk chunk, ChunkPos pos) {
        int crops = 0;
        int water = 0;
        for (int x = 0; x < 16; x++) {
            for (int y = mc.world.getBottomY(); y < mc.world.getTopYInclusive(); y++) {
                for (int z = 0; z < 16; z++) {
                    Block block = chunk.getBlockState(new BlockPos(pos.getStartX() + x, y, pos.getStartZ() + z)).getBlock();
                    if (block instanceof CropBlock || block == Blocks.FARMLAND
                        || block == Blocks.SUGAR_CANE || block == Blocks.BAMBOO
                        || block == Blocks.MELON || block == Blocks.PUMPKIN
                        || block == Blocks.CARROTS || block == Blocks.POTATOES
                        || block == Blocks.WHEAT) crops++;
                    if (block == Blocks.WATER) water++;
                }
            }
        }
        return crops + water * 2;
    }

    @Override public Grade getGrade() { return Grade.S; }
}
