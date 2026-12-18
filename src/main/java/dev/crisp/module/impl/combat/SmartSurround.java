package dev.crisp.module.impl.combat;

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
import net.minecraft.item.*;
import net.minecraft.util.math.*;

public class SmartSurround extends Module {
    private final BooleanSetting autoRepair = addBool("Auto Repair", true);
    private final SliderSetting  repairSpeed= addSlider("Repair Speed", 7, 1, 10);
    private long lastPlace = 0;

    private static final BlockPos[] SURROUND_OFFSETS = {
        new BlockPos(1,0,0), new BlockPos(-1,0,0),
        new BlockPos(0,0,1), new BlockPos(0,0,-1)
    };

    public SmartSurround() { super("Smart Surround", "Places and repairs surround blocks during and after combat", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            long delay = Math.max(30, 300 - repairSpeed.getInt() * 25L);
            if (System.currentTimeMillis() - lastPlace < delay) return;

            BlockPos base = mc.player.getBlockPos();
            for (BlockPos off : SURROUND_OFFSETS) {
                BlockPos target = base.add(off);
                if (mc.world.getBlockState(target).isAir()) {
                    if (placeBlock(target)) { lastPlace = System.currentTimeMillis(); return; }
                }
            }
        });
    }

    private boolean placeBlock(BlockPos pos) {
        for (int i = 0; i < 9; i++) {
            var stack = mc.player.getInventory().getStack(i);
            if (stack.getItem() instanceof BlockItem bi &&
                (bi.getBlock() == Blocks.OBSIDIAN || bi.getBlock() == Blocks.CRYING_OBSIDIAN ||
                 bi.getBlock() == Blocks.NETHERITE_BLOCK)) {
                int prev = mc.player.getInventory().getSelectedSlot();
                mc.player.getInventory().setSelectedSlot(i);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
                mc.player.getInventory().setSelectedSlot(prev);
                return true;
            }
        }
        return false;
    }

    @Override public Grade getGrade() { return Grade.S; }
}
