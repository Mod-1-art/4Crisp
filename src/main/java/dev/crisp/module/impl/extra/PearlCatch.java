package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.util.Hand;
import net.minecraft.item.Items;
import java.util.Random;
public class PearlCatch extends Module {
    private final SliderSetting  interval = addSlider("Interval ticks", 20, 5, 60);
    private final BooleanSetting afk      = addBool("AFK Mode", false);
    private int tickCount = 0;
    private final Random rng = new Random();
    public PearlCatch() { super("Pearl Catch", "Throws and catches ender pearls for rapid repositioning loops", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (mc.player.getMainHandStack().getItem() != Items.ENDER_PEARL &&
                mc.player.getOffHandStack().getItem() != Items.ENDER_PEARL) return;
            if (++tickCount >= interval.getInt()) {
                tickCount = 0;
                if (afk.isEnabled() && rng.nextInt(4) == 0) return;
                Hand hand = mc.player.getOffHandStack().getItem() == Items.ENDER_PEARL ? Hand.OFF_HAND : Hand.MAIN_HAND;
                mc.interactionManager.interactItem(mc.player, hand);
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
