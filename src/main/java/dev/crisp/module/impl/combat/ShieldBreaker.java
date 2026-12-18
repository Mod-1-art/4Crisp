package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.EntityUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.util.Random;

public class ShieldBreaker extends Module {
    private final SliderSetting range = addSlider("Range", 5.0, 1.0, 8.0);
    private int cooldown;
    private final Random rng = new Random();

    public ShieldBreaker() {
        super("Shield Breaker", "Counters shielding players with an axe", Category.COMBAT);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (cooldown > 0) { cooldown--; return; }
            PlayerEntity target = EntityUtil.getNearestPlayer(range.getValue());
            if (target == null || !target.isUsingItem()
                || !target.getActiveItem().isOf(Items.SHIELD)) return;

            for (int i = 0; i < 9; i++) {
                var item = mc.player.getInventory().getStack(i).getItem();
                if (item == Items.NETHERITE_AXE || item == Items.DIAMOND_AXE
                    || item == Items.IRON_AXE || item == Items.GOLDEN_AXE
                    || item == Items.STONE_AXE || item == Items.WOODEN_AXE) {
                    mc.player.getInventory().setSelectedSlot(i);
                    mc.interactionManager.attackEntity(mc.player, target);
                    mc.player.swingHand(Hand.MAIN_HAND);
                    cooldown = 6 + rng.nextInt(2);
                    return;
                }
            }
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
