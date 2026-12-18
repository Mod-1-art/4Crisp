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
import net.minecraft.block.Blocks;
import java.util.Random;

public class AutoTrap extends Module {
    private final SliderSetting range = addSlider("Range", 5.0, 1.0, 8.0);
    private int cooldown;
    private int offsetIndex;
    private final Random rng = new Random();

    private static final BlockPos[] TRAP_PATTERN = {
        new BlockPos(1,0,0), new BlockPos(-1,0,0),
        new BlockPos(0,0,1), new BlockPos(0,0,-1),
        new BlockPos(1,0,1), new BlockPos(-1,0,1),
        new BlockPos(1,0,-1), new BlockPos(-1,0,-1)
    };

    public AutoTrap() { super("Auto Trap", "Traps enemy in blocks during combat", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (cooldown > 0) { cooldown--; return; }
            PlayerEntity target = EntityUtil.getNearestPlayer(range.getValue());
            if (target == null) return;
            int obsidianSlot = findHotbarItem(Blocks.OBSIDIAN);
            if (obsidianSlot < 0) return;
            for (int attempts = 0; attempts < TRAP_PATTERN.length; attempts++) {
                BlockPos pos = target.getBlockPos().add(TRAP_PATTERN[offsetIndex++ % TRAP_PATTERN.length]);
                if (!mc.world.getBlockState(pos).isAir()) continue;
                mc.player.getInventory().setSelectedSlot(obsidianSlot);
                face(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                BlockPos support = pos.down();
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(support), Direction.UP, support, false));
                mc.player.swingHand(Hand.MAIN_HAND);
                cooldown = 3 + rng.nextInt(2);
                return;
            }
        });
    }

    private int findHotbarItem(net.minecraft.block.Block block) {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() instanceof BlockItem item
                && item.getBlock() == block) return i;
        }
        return -1;
    }

    private void face(double x, double y, double z) {
        double dx = x - mc.player.getEyePos().x;
        double dy = y - mc.player.getEyePos().y;
        double dz = z - mc.player.getEyePos().z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        mc.player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        mc.player.setPitch((float) (-Math.toDegrees(Math.atan2(dy, horizontal))));
    }

    @Override public Grade getGrade() { return Grade.B; }
}
