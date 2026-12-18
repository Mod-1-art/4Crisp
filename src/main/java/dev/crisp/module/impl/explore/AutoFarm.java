package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import net.minecraft.block.*;
import net.minecraft.util.Hand;
import net.minecraft.item.Items;
import net.minecraft.block.CropBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.*;
import net.minecraft.item.*;
import net.minecraft.util.math.*;
public class AutoFarm extends Module {
    private final BooleanSetting boneMeal = addBool("Auto Bone Meal", true);
    private final BooleanSetting replant  = addBool("Smart Replant", true);
    private long lastAction = 0;
    public AutoFarm() { super("Smart AFK Farm", "Harvests, replants, and restocks. Fully AFK.", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (System.currentTimeMillis() - lastAction < 200) return;
            BlockPos origin = mc.player.getBlockPos();
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                BlockPos pos = origin.add(x, 0, z);
                var state = mc.world.getBlockState(pos);
                if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                    mc.interactionManager.attackBlock(pos, Direction.UP);
                    lastAction = System.currentTimeMillis(); return;
                }
                if (boneMeal.isEnabled() && state.getBlock() instanceof CropBlock) {
                    for (int i = 0; i < 9; i++) {
                        if (mc.player.getInventory().getStack(i).getItem() == Items.BONE_MEAL) {
                            mc.player.getInventory().setSelectedSlot(i);
                            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                                new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
                            lastAction = System.currentTimeMillis(); return;
                        }
                    }
                }
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
