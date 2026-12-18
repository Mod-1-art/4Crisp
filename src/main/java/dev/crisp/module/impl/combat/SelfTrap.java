package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.util.Hand;
import net.minecraft.item.BlockItem;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.*;
import net.minecraft.util.math.*;

public class SelfTrap extends Module {
    private final SliderSetting triggerHP = addSlider("Trigger HP", 3, 1, 10);
    private boolean trapped = false;
    private long lastPlace = 0;

    private static final BlockPos[] SELF_TRAP = {
        new BlockPos(1,0,0), new BlockPos(-1,0,0),
        new BlockPos(0,0,1), new BlockPos(0,0,-1), new BlockPos(0,1,0)
    };

    public SelfTrap() { super("Self Trap", "Surrounds you with obsidian when HP drops critically low", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (mc.player.getHealth() > triggerHP.getFloat()) { trapped = false; return; }
            if (trapped || System.currentTimeMillis() - lastPlace < 80) return;

            BlockPos base = mc.player.getBlockPos();
            for (BlockPos off : SELF_TRAP) {
                BlockPos pos = base.add(off);
                if (mc.world.getBlockState(pos).isAir()) {
                    for (int i = 0; i < 9; i++) {
                        var s = mc.player.getInventory().getStack(i);
                        if (s.getItem() instanceof BlockItem bi && bi.getBlock() == Blocks.OBSIDIAN) {
                            int prev = mc.player.getInventory().getSelectedSlot();
                            mc.player.getInventory().setSelectedSlot(i);
                            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                                new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
                            mc.player.getInventory().setSelectedSlot(prev);
                            lastPlace = System.currentTimeMillis();
                            return;
                        }
                    }
                }
            }
            trapped = true;
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
