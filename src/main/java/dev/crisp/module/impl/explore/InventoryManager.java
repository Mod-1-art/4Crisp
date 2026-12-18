package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventKey;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;
import dev.crisp.event.impl.EventTick;
import java.util.Random;
public class InventoryManager extends Module {
    private final BooleanSetting autoSort = addBool("Auto Sort", true);
    private final BooleanSetting dropJunk = addBool("Drop Junk", false);
    private int cooldown;
    private final Random rng = new Random();
    public InventoryManager() { super("Inventory Manager", "Auto-organizes inventory on demand or on tick", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (!autoSort.isEnabled() || mc.player == null) return;
            if (cooldown > 0) { cooldown--; return; }
            fillPrioritySlot(1, net.minecraft.item.Items.DIAMOND_SWORD);
            fillPickaxeSlot(8);
            fillPrioritySlot(4, net.minecraft.item.Items.GOLDEN_APPLE);
            cooldown = 20 + rng.nextInt(2);
        });
        bus.subscribe(EventKey.class, e -> {
            if (e.getKey() == getKeyCode() && mc.player != null) sortInventory();
        });
    }
    private void fillPrioritySlot(int hotbarIndex, net.minecraft.item.Item preferred) {
        var current = mc.player.getInventory().getStack(hotbarIndex);
        if (current.isOf(preferred)) return;
        for (int i = 9; i < 36; i++) {
            var stack = mc.player.getInventory().getStack(i);
            if (stack.isOf(preferred)) {
                mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId,
                    i, 36 + hotbarIndex, SlotActionType.SWAP, mc.player);
                return;
            }
        }
    }
    private void fillPickaxeSlot(int hotbarIndex) {
        if (mc.player.getInventory().getStack(hotbarIndex).getItem().toString().contains("pickaxe")) return;
        for (int i = 9; i < 36; i++) {
            var stack = mc.player.getInventory().getStack(i);
            if (stack.getItem().toString().contains("pickaxe")) {
                mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId,
                    i, 36 + hotbarIndex, SlotActionType.SWAP, mc.player);
                return;
            }
        }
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
