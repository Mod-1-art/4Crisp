package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.EntityUtil;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.*;
import net.minecraft.util.math.*;

public class AutoTrap extends Module {
    private final SliderSetting trapSpeed = addSlider("Trap Speed", 5, 1, 10);
    private long lastPlace = 0;

    private static final BlockPos[] TRAP_PATTERN = {
        new BlockPos(0,2,0),
        new BlockPos(1,1,0), new BlockPos(-1,1,0),
        new BlockPos(0,1,1), new BlockPos(0,1,-1)
    };

    public AutoTrap() { super("Auto Trap", "Traps enemy in blocks during combat", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            long delay = Math.max(50, 400 - trapSpeed.getInt() * 35L);
            if (System.currentTimeMillis() - lastPlace < delay) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(4.0);
            if (target == null) return;

            BlockPos base = target.getBlockPos();
            for (BlockPos off : TRAP_PATTERN) {
                BlockPos pos = base.add(off);
                if (mc.world.getBlockState(pos).isAir()) {
                    for (int i = 0; i < 9; i++) {
                        var s = mc.player.getInventory().getStack(i);
                        if (s.getItem() instanceof BlockItem) {
                            int prev = mc.player.getInventory().getSelectedSlot();
                            mc.player.getInventory().setSelectedSlot(i);
                            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                                new BlockHitResult(Vec3d.ofCenter(pos), Direction.DOWN, pos, false));
                            mc.player.getInventory().setSelectedSlot(prev);
                            lastPlace = System.currentTimeMillis();
                            return;
                        }
                    }
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.B; }
}
