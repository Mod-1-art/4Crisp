package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import net.minecraft.util.Hand;
import net.minecraft.item.BlockItem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
public class HoleFiller extends Module {
    private final BooleanSetting enemyHoles = addBool("Fill Enemy Holes", false);
    private long lastFill = 0;
    public HoleFiller() { super("Hole Filler", "Fills holes nearby — user protection or enemy denial", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (System.currentTimeMillis() - lastFill < 150) return;
            BlockPos p = mc.player.getBlockPos().down();
            if (mc.world.getBlockState(p).isAir()) {
                for (int i = 0; i < 9; i++) {
                    var s = mc.player.getInventory().getStack(i);
                    if (!s.isEmpty() && s.getItem() instanceof BlockItem) {
                        int prev = mc.player.getInventory().getSelectedSlot();
                        mc.player.getInventory().setSelectedSlot(i);
                        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                            new BlockHitResult(Vec3d.ofCenter(p), Direction.UP, p, false));
                        mc.player.getInventory().setSelectedSlot(prev);
                        lastFill = System.currentTimeMillis();
                        return;
                    }
                }
            }
        });
    }
    @Override public Grade getGrade() { return Grade.A; }
}
