package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.util.EntityUtil;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import java.util.Random;
public class AutoWeb extends Module {
    private long lastPlace = 0;
    private final Random rng = new Random();
    public AutoWeb() { super("Auto Web", "Places cobwebs on enemies to restrict their movement", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (System.currentTimeMillis() - lastPlace < 500) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(5.0);
            if (target == null) return;
            for (int i = 0; i < 9; i++) {
                var s = mc.player.getInventory().getStack(i);
                if (!s.isEmpty() && s.getItem() instanceof BlockItem bi && bi.getBlock() == Blocks.COBWEB) {
                    var pos = target.getBlockPos();
                    int prev = mc.player.getInventory().getSelectedSlot();
                    mc.player.getInventory().setSelectedSlot(i);
                    mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
                    mc.player.getInventory().setSelectedSlot(prev);
                    lastPlace = System.currentTimeMillis() + rng.nextInt(2) * 40L;
                    return;
                }
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
