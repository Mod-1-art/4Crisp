package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.item.Items;
import java.util.Random;

public class AutoTotem extends Module {
    private final SliderSetting delay = addSlider("Delay", 3.0, 1.0, 20.0);
    private final BooleanSetting predictFallDamage = addBool("Predict Fall Damage", true);
    private final BooleanSetting randomize = addBool("Randomize Timing", true);
    private final Random rng = new Random();
    private int cooldownTicks = 0;

    public AutoTotem() { super("Auto Totem", "Instantly moves totems to offhand the frame they are used", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onTick() {
        if (mc.player == null || mc.interactionManager == null) return;
        boolean fallingDangerously = predictFallDamage.isEnabled() && mc.player.fallDistance >= 2.0f;
        if (cooldownTicks > 0 && !fallingDangerously) {
            cooldownTicks--;
            if (cooldownTicks > 0) return;
        }
        if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;

        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                int containerSlot = i < 9 ? 36 + i : i;
                mc.interactionManager.clickSlot(
                    mc.player.currentScreenHandler.syncId,
                    containerSlot, 40, SlotActionType.SWAP, mc.player);
                cooldownTicks = delay.getInt() + (randomize.isEnabled() ? rng.nextInt(2) : 0);
                return;
            }
        }
    }

    @Override public Grade getGrade() { return Grade.S; }
}
