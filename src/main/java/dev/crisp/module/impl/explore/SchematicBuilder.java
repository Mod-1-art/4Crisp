package dev.crisp.module.impl.explore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.nbt.NbtString;
import net.minecraft.nbt.NbtIo;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.util.SchematicBlock;

public final class SchematicBuilder extends Module {
    private static final long MAX_NBT_BYTES = 128L * 1024L * 1024L;

    public SchematicBuilder() {
        super("Schematic Builder", "Loads Litematica schematic data", Category.EXPLORE);
    }

    public static SchematicData load(Path file) throws IOException {
        NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.of(MAX_NBT_BYTES));
        NbtCompound metadata = root.getCompoundOrEmpty("Metadata");
        NbtCompound regions = root.getCompoundOrEmpty("Regions");
        List<SchematicBlock> blocks = new ArrayList<>();
        int boundsMinX = Integer.MAX_VALUE, boundsMinY = Integer.MAX_VALUE, boundsMinZ = Integer.MAX_VALUE;
        int boundsMaxX = Integer.MIN_VALUE, boundsMaxY = Integer.MIN_VALUE, boundsMaxZ = Integer.MIN_VALUE;

        for (String regionName : regions.getKeys()) {
            NbtCompound region = regions.getCompoundOrEmpty(regionName);
            NbtCompound position = region.getCompoundOrEmpty("Position");
            NbtCompound size = region.getCompoundOrEmpty("Size");
            int sizeX = size.getInt("x", 0);
            int sizeY = size.getInt("y", 0);
            int sizeZ = size.getInt("z", 0);
            int absX = Math.abs(sizeX);
            int absY = Math.abs(sizeY);
            int absZ = Math.abs(sizeZ);
            if (absX == 0 || absY == 0 || absZ == 0) continue;

            int originX = position.getInt("x", 0);
            int originY = position.getInt("y", 0);
            int originZ = position.getInt("z", 0);
            int stepX = sizeX < 0 ? -1 : 1;
            int stepY = sizeY < 0 ? -1 : 1;
            int stepZ = sizeZ < 0 ? -1 : 1;
            int endX = originX + (absX - 1) * stepX;
            int endY = originY + (absY - 1) * stepY;
            int endZ = originZ + (absZ - 1) * stepZ;
            boundsMinX = Math.min(boundsMinX, Math.min(originX, endX));
            boundsMinY = Math.min(boundsMinY, Math.min(originY, endY));
            boundsMinZ = Math.min(boundsMinZ, Math.min(originZ, endZ));
            boundsMaxX = Math.max(boundsMaxX, Math.max(originX, endX));
            boundsMaxY = Math.max(boundsMaxY, Math.max(originY, endY));
            boundsMaxZ = Math.max(boundsMaxZ, Math.max(originZ, endZ));

            NbtList paletteTag = region.getListOrEmpty("BlockStatePalette");
            List<BlockState> palette = new ArrayList<>(paletteTag.size());
            for (int i = 0; i < paletteTag.size(); i++) {
                palette.add(resolveBlockState(readPaletteName(paletteTag.get(i))));
            }
            if (palette.isEmpty()) continue;

            long[] packedStates = region.getLongArray("BlockStates").orElse(new long[0]);
            int bitsPerEntry = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
            int entriesPerLong = 64 / bitsPerEntry;
            long valueMask = (1L << bitsPerEntry) - 1L;
            long volume = (long) absX * absY * absZ;

            for (long index = 0; index < volume; index++) {
                long wordIndex = index / entriesPerLong;
                if (wordIndex >= packedStates.length) break;
                int bitOffset = (int) (index % entriesPerLong) * bitsPerEntry;
                int paletteIndex = (int) ((packedStates[(int) wordIndex] >>> bitOffset) & valueMask);
                if (paletteIndex >= palette.size()) continue;
                BlockState state = palette.get(paletteIndex);
                if (state.isAir()) continue;

                int x = (int) (index % absX);
                int z = (int) ((index / absX) % absZ);
                int y = (int) (index / ((long) absX * absZ));
                BlockPos localPos = new BlockPos(
                    originX + x * stepX,
                    originY + y * stepY,
                    originZ + z * stepZ);
                blocks.add(new SchematicBlock(localPos, state));
            }
        }

        String name = metadata.getString("Name", file.getFileName().toString());
        int regionCount = metadata.getInt("RegionCount", regions.getSize());
        int totalBlocks = metadata.getInt("TotalBlocks", blocks.size());
        BlockPos min = boundsMinX == Integer.MAX_VALUE ? BlockPos.ORIGIN : new BlockPos(boundsMinX, boundsMinY, boundsMinZ);
        BlockPos max = boundsMaxX == Integer.MIN_VALUE ? BlockPos.ORIGIN : new BlockPos(boundsMaxX, boundsMaxY, boundsMaxZ);
        return new SchematicData(name, regionCount, totalBlocks, blocks, min, max);
    }

    private static String readPaletteName(NbtElement entry) {
        if (entry instanceof NbtCompound compound) {
            return compound.getString("Name", "minecraft:air");
        }
        if (entry instanceof NbtString string) {
            return string.asString().orElse("minecraft:air");
        }
        return "minecraft:air";
    }

    private static BlockState resolveBlockState(String stateString) {
        int propertiesStart = stateString.indexOf('[');
        String blockId = propertiesStart >= 0 ? stateString.substring(0, propertiesStart) : stateString;
        Identifier identifier = Identifier.tryParse(blockId);
        if (identifier == null) return Blocks.AIR.getDefaultState();
        Block block = Registries.BLOCK.get(identifier);
        return block == null ? Blocks.AIR.getDefaultState() : block.getDefaultState();
    }

    public record SchematicData(String name, int regionCount, int totalBlocks, List<SchematicBlock> blocks,
                                BlockPos minLocal, BlockPos maxLocal) {}
}