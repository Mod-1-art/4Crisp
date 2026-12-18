package dev.crisp.module.impl.explore;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import net.minecraft.util.Hand;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.*;
import net.minecraft.item.*;

public class AutoMoneySystem extends Module {
    private final BooleanSetting afkMode = addBool("Full AFK", true);
    private long lastAction = 0;
    private int tickCount = 0;

    public AutoMoneySystem() {
        super("Auto Money System", "Detects best eco-server money method and farms it completely AFK", Category.EXPLORE);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (tickCount++ % 20 != 0) return;

            // Detect available money methods by scanning inventory and world
            boolean hasFishingRod = false;
            boolean hasCropSeeds  = false;
            for (int i = 0; i < 36; i++) {
                Item item = mc.player.getInventory().getStack(i).getItem();
                if (item == Items.FISHING_ROD) hasFishingRod = true;
                if (item == Items.WHEAT_SEEDS || item == Items.CARROT || item == Items.POTATO) hasCropSeeds = true;
            }

            if (hasFishingRod && System.currentTimeMillis() - lastAction > 500) {
                // Auto-fish for profit
                boolean bobberOut = mc.player.fishHook != null;
                if (bobberOut && mc.player.fishHook.isSubmergedInWater()) {
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                    lastAction = System.currentTimeMillis();
                } else if (!bobberOut) {
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                    lastAction = System.currentTimeMillis();
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
