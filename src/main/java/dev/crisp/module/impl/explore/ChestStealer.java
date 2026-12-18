package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
public class ChestStealer extends Module {
    private final SliderSetting speed = addSlider("Speed", 8, 1, 20);
    private long lastSteal = 0;
    private int emptyTicks = 0;
    public ChestStealer() { super("Chest Stealer", "Rapidly loots all items from open chests", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (!(mc.player.currentScreenHandler instanceof GenericContainerScreenHandler handler)) return;
            long delay = 1000L / speed.getInt();
            if (System.currentTimeMillis() - lastSteal < delay) return;
            for (int i = 0; i < handler.getRows() * 9; i++) {
                if (!handler.getSlot(i).getStack().isEmpty()) {
                    mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
                    lastSteal = System.currentTimeMillis();
                    emptyTicks = 0;
                    return;
                }
            }
            if (++emptyTicks >= 20) mc.player.closeHandledScreen();
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
