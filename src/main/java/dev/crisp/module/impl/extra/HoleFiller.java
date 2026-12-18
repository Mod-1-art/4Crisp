package dev.crisp.module.impl.extra;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

public class HoleFiller extends Module {
    private final BooleanSetting enemyHoles = addBool("Fill Enemy Holes", false);
    private long lastFill = 0;
    private final Random rng = new Random();

    public HoleFiller() {
        super("Hole Filler", "Fills holes nearby — user protection or enemy denial", Category.EXTRA);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (System.currentTimeMillis() - lastFill < 150) return;
            BlockPos p = mc.player.getBlockPos().down();
            if (mc.world.getBlockState(p).isAir()) {
                for (int i = 0; i < 9; i++) {
                    var s = mc.player.getInventory().getStack(i);
                    if (!s.isEmpty() && s.getItem() instanceof BlockItem) {
                        mc.player.getInventory().setSelectedSlot(i);
                        face(p);
                        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                            new BlockHitResult(Vec3d.ofCenter(p), Direction.UP, p, false));
                        mc.player.swingHand(Hand.MAIN_HAND);
                        lastFill = System.currentTimeMillis() + rng.nextInt(2) * 20L;
                        return;
                    }
                }
            }
        });
    }

    private void face(BlockPos pos) {
        double dx = pos.getX() + 0.5 - mc.player.getEyePos().x;
        double dy = pos.getY() + 0.5 - mc.player.getEyePos().y;
        double dz = pos.getZ() + 0.5 - mc.player.getEyePos().z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        mc.player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        mc.player.setPitch((float) (-Math.toDegrees(Math.atan2(dy, horizontal))));
    }

    @Override public Grade getGrade() { return Grade.A; }
}
