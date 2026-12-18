package dev.crisp.module.impl.movement;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.util.Hand;
import net.minecraft.item.BlockItem;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
public class Scaffold extends Module {
    private final BooleanSetting safeWalk  = addBool("Safe Walk", true);
    private final BooleanSetting fastPlace = addBool("Fast Place", true);
    private long lastPlace = 0;
    public Scaffold() { super("Scaffold", "Auto-places blocks under you while moving", Category.MOVEMENT); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }
    @Override protected void onTick() {
        if (mc.player == null || mc.world == null) return;
        long delay = fastPlace.isEnabled() ? 50 : 100;
        if (System.currentTimeMillis() - lastPlace < delay) return;
        BlockPos below = mc.player.getBlockPos().down();
        if (mc.world.getBlockState(below).isAir()) {
            // Find a block to place
            for (int i = 0; i < 9; i++) {
                var stack = mc.player.getInventory().getStack(i);
                if (!stack.isEmpty() && stack.getItem() instanceof BlockItem bi
                    && bi.getBlock() != Blocks.AIR) {
                    int prev = mc.player.getInventory().getSelectedSlot();
                    mc.player.getInventory().setSelectedSlot(i);
                    mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(below), Direction.UP, below, false));
                    mc.player.getInventory().setSelectedSlot(prev);
                    lastPlace = System.currentTimeMillis();
                    break;
                }
            }
        }
    }
    @Override public Grade getGrade() { return Grade.S; }
}
