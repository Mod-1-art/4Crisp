package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.util.Hand;
import net.minecraft.component.DataComponentTypes;
import java.util.Random;
public class AutoEat extends Module {
    private final SliderSetting healthThreshold = addSlider("Health", 10.0, 1.0, 20.0);
    private final ModeSetting item = addMode("Item", new String[]{"Gapple", "Food"}, "Gapple");
    private final SliderSetting hungerThreshold = addSlider("Eat at Hunger", 16, 1, 20);
    private final BooleanSetting randomize = addBool("Randomize Timing", true);
    private int cooldownTicks;
    private int useTicks;
    private final Random rng = new Random();
    public AutoEat() { super("Auto Eat / Gapple", "Automatically eats food or golden apples when hungry", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.interactionManager == null) return;
            if (cooldownTicks > 0) {
                cooldownTicks--;
                if (cooldownTicks > 0) return;
            }
            if (useTicks > 0) {
                useTicks--;
                mc.options.useKey.setPressed(useTicks > 0);
                if (useTicks == 0) cooldownTicks = 20 + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                return;
            }
            if (item.is("Gapple") ? mc.player.getHealth() > healthThreshold.getValue()
                : mc.player.getHungerManager().getFoodLevel() > 14) return;
            for (int i = 0; i < 9; i++) {
                var stack = mc.player.getInventory().getStack(i);
                boolean gapple = stack.getItem() == net.minecraft.item.Items.GOLDEN_APPLE
                    || stack.getItem() == net.minecraft.item.Items.ENCHANTED_GOLDEN_APPLE;
                if (!stack.isEmpty() && (item.is("Gapple") ? gapple : stack.contains(DataComponentTypes.FOOD))) {
                    mc.player.getInventory().setSelectedSlot(i);
                    if (item.is("Gapple")) {
                        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                        cooldownTicks = 20 + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                    } else {
                        useTicks = 32 + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                        mc.options.useKey.setPressed(true);
                    }
                    return;
                }
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
