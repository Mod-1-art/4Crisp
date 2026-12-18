package dev.crisp.module.impl.explore;
import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import java.util.*;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
public class PortalMapper extends Module {
    private final BooleanSetting showHighway = addBool("Show Highway", true);
    private final Set<BlockPos> knownPortals = new HashSet<>();
    public PortalMapper() { super("Portal Mapper", "Maps Nether portals in loaded chunks, links OW coords", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            BlockPos origin = mc.player.getBlockPos();
            for (int x = -32; x <= 32; x++) for (int y = -60; y <= 60; y++) for (int z = -32; z <= 32; z++) {
                BlockPos p = origin.add(x,y,z);
                if (mc.world.getBlockState(p).getBlock() == Blocks.NETHER_PORTAL) {
                    if (knownPortals.add(p)) {
                        boolean nether = mc.world.getRegistryKey().equals(net.minecraft.world.World.NETHER);
                        BlockPos ow = nether ? new BlockPos(p.getX()*8, p.getY(), p.getZ()*8)
                                             : new BlockPos(p.getX()/8, p.getY(), p.getZ()/8);
                        FourCrispClient.LOGGER.info("[PortalMapper] Portal at {} ↔ OW {}", p, ow);
                    }
                }
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
