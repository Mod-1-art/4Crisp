package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import net.minecraft.util.Hand;
import net.minecraft.item.BlockItem;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
public class AutoSurround extends Module {
    private long lastPlace = 0;
    public AutoSurround() { super("Auto Surround", "Places obsidian blocks around your feet for protection", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (System.currentTimeMillis() - lastPlace < 100) return;
            BlockPos pos = mc.player.getBlockPos();
            BlockPos[] surrounds = {pos.north(), pos.south(), pos.east(), pos.west()};
            for (BlockPos sp : surrounds) {
                if (mc.world.getBlockState(sp).isAir()) {
                    for (int i = 0; i < 9; i++) {
                        var stack = mc.player.getInventory().getStack(i);
                        if (!stack.isEmpty() && stack.getItem() instanceof BlockItem bi
                            && (bi.getBlock() == Blocks.OBSIDIAN || bi.getBlock() == Blocks.CRYING_OBSIDIAN)) {
                            int prev = mc.player.getInventory().getSelectedSlot();
                            mc.player.getInventory().setSelectedSlot(i);
                            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                                new BlockHitResult(Vec3d.ofCenter(sp), Direction.UP, sp, false));
                            mc.player.getInventory().setSelectedSlot(prev);
                            lastPlace = System.currentTimeMillis();
                            return;
                        }
                    }
                }
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
