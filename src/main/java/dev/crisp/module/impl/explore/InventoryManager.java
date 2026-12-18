package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventKey;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;
public class InventoryManager extends Module {
    private final BooleanSetting autoSort = addBool("Auto Sort", true);
    private final BooleanSetting dropJunk = addBool("Drop Junk", false);
    public InventoryManager() { super("Inventory Manager", "Auto-organizes inventory on demand or on tick", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventKey.class, e -> {
            if (e.getKey() == getKeyCode() && mc.player != null) sortInventory();
        });
    }
    private void sortInventory() {
        if (mc.player == null) return;
        // Sort by item ID - simple bubble sort of slots 9-35
        for (int i = 9; i < 35; i++) {
            for (int j = i+1; j < 36; j++) {
                var a = mc.player.getInventory().getStack(i);
                var b = mc.player.getInventory().getStack(j);
                if (!a.isEmpty() && !b.isEmpty()) {
                    String an = a.getItem().getTranslationKey();
                    String bn = b.getItem().getTranslationKey();
                    if (an.compareTo(bn) > 0) {
                        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, i, j, SlotActionType.SWAP, mc.player);
                    }
                }
            }
        }
    }
    @Override public Grade getGrade() { return Grade.S; }
}
