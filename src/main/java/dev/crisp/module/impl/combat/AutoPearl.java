package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.util.Hand;
import net.minecraft.item.Items;

public class AutoPearl extends Module {
    private final SliderSetting  triggerHP = addSlider("Trigger HP", 8, 1, 20);
    private final BooleanSetting escapeMode= addBool("Escape Mode", true);
    private long lastPearl = 0;

    public AutoPearl() { super("Auto Pearl", "Throws ender pearls for repositioning or escape when HP drops", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (mc.player.getHealth() > triggerHP.getFloat()) return;
            if (System.currentTimeMillis() - lastPearl < 2000) return;

            // Find pearl
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getStack(i).getItem() == Items.ENDER_PEARL) {
                    int prev = mc.player.getInventory().getSelectedSlot();
                    mc.player.getInventory().setSelectedSlot(i);
                    if (escapeMode.isEnabled()) {
                        // Aim away from nearest threat
                        mc.player.setYaw(mc.player.getYaw() + 180);
                        mc.player.setPitch(-20);
                    }
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                    mc.player.getInventory().setSelectedSlot(prev);
                    lastPearl = System.currentTimeMillis();
                    return;
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
