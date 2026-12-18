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

public class SurroundBreaker extends Module {
    private final SliderSetting breakSpeed = addSlider("Break Speed", 7, 1, 10);
    private long lastBreak = 0;

    public SurroundBreaker() { super("Surround Breaker", "Rapidly destroys enemy defensive surround blocks", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            long delay = Math.max(20, 250 - breakSpeed.getInt() * 20L);
            if (System.currentTimeMillis() - lastBreak < delay) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(5.0);
            if (target == null) return;

            BlockPos base = target.getBlockPos();
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                BlockPos check = base.add(x, 0, z);
                var blk = mc.world.getBlockState(check).getBlock();
                if (!mc.world.getBlockState(check).isAir() && blk != Blocks.AIR) {
                    if (mc.getNetworkHandler() != null) {
                        mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(
                            PlayerActionC2SPacket.Action.START_DESTROY_BLOCK, check, Direction.UP, 0));
                        mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(
                            PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, check, Direction.UP, 0));
                        lastBreak = System.currentTimeMillis();
                        return;
                    }
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
