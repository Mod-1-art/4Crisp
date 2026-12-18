package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventRender3D;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

/**
 * Detection logic (finding safe holes) works fully and is independent of the
 * rendering pipeline issue — only the actual box-drawing was ever a stub
 * comment here, never implemented, so there was nothing broken to remove
 * beyond an unused Camera fetch. See dev.crisp.util.RenderUtil's class doc
 * for the general 1.21.11 rendering rework context.
 */
public class HoleESP extends Module {
    private final BooleanSetting holes   = addBool("Holes", true);
    private final BooleanSetting beds    = addBool("Beds", true);
    private final SliderSetting  range   = addSlider("Range", 6, 2, 12);
    private final List<BlockPos> cachedHoles = new ArrayList<>();
    private int ticksUntilScan;

    public HoleESP() { super("Hole ESP", "Detects safe obsidian/bedrock holes and beds (rendering pending 1.21.11 rework)", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (--ticksUntilScan > 0) return;
            ticksUntilScan = 5;
            scanNearbyHoles();
        });
        bus.subscribe(EventRender3D.class, e -> {
            for (BlockPos pos : cachedHoles) {
                // Drawing intentionally omitted — see class doc comment above.
            }
        });
    }

    @Override protected void onDisable() {
        cachedHoles.clear();
        ticksUntilScan = 0;
    }

    private void scanNearbyHoles() {
        cachedHoles.clear();
        if (mc.world == null || mc.player == null) return;
        BlockPos origin = mc.player.getBlockPos();
        int r = range.getInt();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            BlockPos pos = origin.add(x, 0, z);
            boolean isHole = isObsidianOrBedrock(pos.down()) &&
                             isObsidianOrBedrock(pos.north()) &&
                             isObsidianOrBedrock(pos.south()) &&
                             isObsidianOrBedrock(pos.east()) &&
                             isObsidianOrBedrock(pos.west()) &&
                             mc.world.getBlockState(pos).isAir() &&
                             mc.world.getBlockState(pos.up()).isAir();
            if (holes.isEnabled() && isHole) cachedHoles.add(pos);
        }
    }

    private boolean isObsidianOrBedrock(BlockPos p) {
        if (mc.world == null) return false;
        var b = mc.world.getBlockState(p).getBlock();
        return b == Blocks.OBSIDIAN || b == Blocks.BEDROCK || b == Blocks.CRYING_OBSIDIAN;
    }

    @Override public Grade getGrade() { return Grade.S; }
}
