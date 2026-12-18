package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import net.minecraft.item.ItemStack;
import net.minecraft.block.BlockState;
public class AutoTool extends Module {
    public AutoTool() { super("Auto Tool", "Switches to best tool for target block automatically", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null || mc.crosshairTarget == null) return;
            if (!(mc.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult bhr)) return;
            BlockState state = mc.world.getBlockState(bhr.getBlockPos());
            float bestSpeed = -1;
            int bestSlot = mc.player.getInventory().getSelectedSlot();
            for (int i = 0; i < 9; i++) {
                ItemStack s = mc.player.getInventory().getStack(i);
                float spd = s.getMiningSpeedMultiplier(state);
                if (spd > bestSpeed) { bestSpeed = spd; bestSlot = i; }
            }
            mc.player.getInventory().setSelectedSlot(bestSlot);
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
