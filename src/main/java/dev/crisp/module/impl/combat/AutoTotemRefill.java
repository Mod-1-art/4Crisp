package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.item.Items;

public class AutoTotemRefill extends Module {
    private final SliderSetting threshold = addSlider("Stock Threshold", 1, 1, 5);

    public AutoTotemRefill() { super("Auto Totem Refill", "Keeps totems stocked from inventory into offhand", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) return;

            // Count totems not in offhand
            int totemCount = 0;
            int firstSlot = -1;
            for (int i = 0; i < 36; i++) {
                if (mc.player.getInventory().getStack(i).getItem() == Items.TOTEM_OF_UNDYING) {
                    totemCount++;
                    if (firstSlot < 0) firstSlot = i;
                }
            }
            if (totemCount < threshold.getInt() || firstSlot < 0) return;

            // Move to offhand
            var sh = mc.player.playerScreenHandler;
            int slot = firstSlot < 9 ? firstSlot + 36 : firstSlot;
            mc.interactionManager.clickSlot(sh.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(sh.syncId, 45, 0, SlotActionType.PICKUP, mc.player);
            if (!mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
                mc.interactionManager.clickSlot(sh.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
