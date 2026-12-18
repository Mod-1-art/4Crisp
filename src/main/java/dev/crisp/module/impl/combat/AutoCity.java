package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.EntityUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.math.*;

public class AutoCity extends Module {
    private final SliderSetting speed = addSlider("Mine Speed", 7, 1, 10);
    private long lastMine = 0;

    private static final BlockPos[] SURROUND_OFFSETS = {
        new BlockPos(1,0,0), new BlockPos(-1,0,0),
        new BlockPos(0,0,1), new BlockPos(0,0,-1), new BlockPos(0,-1,0)
    };

    public AutoCity() { super("Auto City", "Mines enemy surround blocks (crystals/obsidian) automatically", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (System.currentTimeMillis() - lastMine < (300 - speed.getInt() * 25L)) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(5.0);
            if (target == null) return;

            BlockPos targetBase = target.getBlockPos();
            for (BlockPos off : SURROUND_OFFSETS) {
                BlockPos check = targetBase.add(off);
                var block = mc.world.getBlockState(check).getBlock();
                if (block == Blocks.OBSIDIAN || block == Blocks.CRYING_OBSIDIAN || block == Blocks.NETHERITE_BLOCK) {
                    if (mc.getNetworkHandler() != null) {
                        mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(
                            PlayerActionC2SPacket.Action.START_DESTROY_BLOCK, check, Direction.UP, 0));
                        mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(
                            PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, check, Direction.UP, 0));
                        lastMine = System.currentTimeMillis();
                        return;
                    }
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
