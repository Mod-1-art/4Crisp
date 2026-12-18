package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.ModeSetting;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.EntityUtil;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

public class Surround extends Module {
    private final ModeSetting trigger = addMode("Trigger", new String[]{"Always", "Threat"}, "Threat");
    private final SliderSetting range = addSlider("Range", 6.0, 1.0, 10.0);
    private int cooldown;
    private final Random rng = new Random();

    private static final BlockPos[] OFFSETS = {
        new BlockPos(1,0,0), new BlockPos(-1,0,0),
        new BlockPos(0,0,1), new BlockPos(0,0,-1)
    };

    public Surround() {
        super("Surround", "Places obsidian around your feet", Category.COMBAT);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null) return;
        if (trigger.is("Threat") && EntityUtil.getNearestPlayer(range.getValue()) == null) return;
        if (cooldown > 0) { cooldown--; return; }
        int slot = findObsidian();
        if (slot < 0) return;
        for (BlockPos offset : OFFSETS) {
            BlockPos target = mc.player.getBlockPos().add(offset);
            if (!mc.world.getBlockState(target).isAir()) continue;
            mc.player.getInventory().setSelectedSlot(slot);
            face(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(target.down()), Direction.UP, target.down(), false));
            mc.player.swingHand(Hand.MAIN_HAND);
            cooldown = 3 + rng.nextInt(2);
            return;
        }
    }

    private int findObsidian() {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() instanceof BlockItem item
                && (item.getBlock() == Blocks.OBSIDIAN || item.getBlock() == Blocks.CRYING_OBSIDIAN)) return i;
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
}
