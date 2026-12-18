package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import net.minecraft.util.Hand;
import net.minecraft.item.Items;
public class AutoFish extends Module {
    private long lastCast = 0;
    public AutoFish() { super("Auto Fish", "Fully automatic fishing with smart cast timing", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (mc.player.getMainHandStack().getItem() != Items.FISHING_ROD) return;
            boolean bobberOut = mc.player.fishHook != null;
            if (bobberOut && mc.player.fishHook.isSubmergedInWater()) {
                if (System.currentTimeMillis() - lastCast > 500) {
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                    lastCast = System.currentTimeMillis();
                }
            } else if (!bobberOut && System.currentTimeMillis() - lastCast > 1000) {
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                lastCast = System.currentTimeMillis();
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
