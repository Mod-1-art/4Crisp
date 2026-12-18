package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.util.Random;

public class AutoGapple extends Module {
    private final SliderSetting health = addSlider("Health", 5.0, 1.0, 20.0);
    private final BooleanSetting randomize = addBool("Randomize Timing", true);
    private int cooldown;
    private final Random rng = new Random();

    public AutoGapple() {
        super("Auto Gapple", "Uses a golden apple at low health", Category.COMBAT);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.interactionManager == null) return;
            if (cooldown > 0) { cooldown--; return; }
            if (mc.player.getHealth() > health.getValue()) return;
            for (int i = 0; i < 9; i++) {
                var stack = mc.player.getInventory().getStack(i);
                if (stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) {
                    mc.player.getInventory().setSelectedSlot(i);
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                    cooldown = 20 + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                    return;
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
