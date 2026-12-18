package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import net.minecraft.screen.slot.SlotActionType;
import java.util.Random;
public class HotbarRefill extends Module {
    private int cooldown;
    private final Random rng = new Random();
    public HotbarRefill() { super("Hotbar Refill", "Restocks empty hotbar slots from inventory", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (cooldown > 0) { cooldown--; return; }
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getStack(i).isEmpty()) {
                    // Find matching item in main inventory
                    for (int j = 9; j < 36; j++) {
                        if (!mc.player.getInventory().getStack(j).isEmpty()) {
                            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId,
                                j, 36 + i, SlotActionType.SWAP, mc.player);
                            cooldown = 2 + rng.nextInt(2);
                            break;
                        }
                    }
                }
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
