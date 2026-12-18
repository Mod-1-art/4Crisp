package dev.crisp.util;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public final class SchematicBlock {
    private final BlockPos localPos;
    private final BlockState state;
    private boolean placed;
    private boolean obstructed;

    public SchematicBlock(BlockPos localPos, BlockState state) {
        this.localPos = localPos.toImmutable();
        this.state = state;
    }

    public BlockPos getLocalPos() { return localPos; }
    public BlockState getState() { return state; }
    public boolean isPlaced() { return placed; }
    public void setPlaced(boolean placed) { this.placed = placed; }
    public boolean isObstructed() { return obstructed; }
    public void setObstructed(boolean obstructed) { this.obstructed = obstructed; }
}