package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.EntityUtil;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;

public class ShieldBreaker extends Module {
    private final SliderSetting breakDelay = addSlider("Break Delay ms", 50, 0, 200);
    private long lastBreak = 0;

    public ShieldBreaker() { super("Shield Breaker", "Counters shielding players with axe timing exploit", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (System.currentTimeMillis() - lastBreak < breakDelay.getInt()) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(5.0);
            if (target == null) return;

            // Target is blocking with shield
            if (target.isBlocking()) {
                // Find axe — axes disable shields on hit
                for (int i = 0; i < 9; i++) {
                    var item = mc.player.getInventory().getStack(i).getItem();
                    if (item == Items.NETHERITE_AXE || item == Items.DIAMOND_AXE ||
                        item == Items.IRON_AXE || item == Items.GOLDEN_AXE || item == Items.STONE_AXE || item == Items.WOODEN_AXE) {
                        int prev = mc.player.getInventory().getSelectedSlot();
                        mc.player.getInventory().setSelectedSlot(i);
                        mc.interactionManager.attackEntity(mc.player, target);
                        mc.player.swingHand(Hand.MAIN_HAND);
                        mc.player.getInventory().setSelectedSlot(prev);
                        lastBreak = System.currentTimeMillis();
                        return;
                    }
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
