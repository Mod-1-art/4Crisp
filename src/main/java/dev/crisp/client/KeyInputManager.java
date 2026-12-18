package dev.crisp.client;

import dev.crisp.event.impl.EventKey;
import dev.crisp.gui.clickgui.ClickGUI;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/**
 * Mixin-free keybind detection, polled once per client tick.
 *
 * REPLACES: the old MixinKeyboard Mixin, which crashed the game on launch.
 * The real crash log showed Mixin's own exact expected descriptor for 1.21.11's
 * Keyboard#onKey — the method was restructured to take a single consolidated
 * input-event object (shown in the crash as KeyInput) instead of the
 * separate (window, key, scancode, action, modifiers) parameters every older
 * version used. Rather than guess at that unfamiliar object's shape with no
 * way to verify it, this uses the officially documented, Mixin-free approach
 * instead: GLFW.glfwGetKey(window, key) polled once per tick via
 * ClientTickEvents (confirmed stable, version-independent GLFW API — see
 * Fabric's own "Key Mappings 1.21.11" doc page, which recommends exactly this
 * poll-based pattern over Mixin-based interception for custom keybinds).
 *
 * This also replaces the old Right Shift → ClickGUI toggle that lived inside
 * the broken Mixin.
 */
public class KeyInputManager {

    private final Set<Integer> heldLastTick = new HashSet<>();
    private static final int RIGHT_SHIFT = GLFW.GLFW_KEY_RIGHT_SHIFT;

    public void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
    }

    private void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long handle = mc.getWindow().getHandle();

        // Right Shift — toggle ClickGUI (was previously in the broken Mixin)
        handleKey(handle, RIGHT_SHIFT, () -> {
            if (mc.currentScreen instanceof ClickGUI) {
                mc.setScreen(null);
            } else {
                mc.setScreen(FourCrispClient.getInstance().getClickGUI());
            }
        });

        // Dispatch to every module's bound key (module.getKeyCode() set via
        // the ClickGUI's own keybind-capture UI — unchanged from before).
        for (Module_KeyCheck m : collectBoundKeys()) {
            handleKey(handle, m.keyCode, () ->
                FourCrispClient.getInstance().getEventBus().post(new EventKey(m.keyCode)));
        }
    }

    /** Fires the action once per press, not once per tick while held. */
    private void handleKey(long handle, int key, Runnable onPress) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return;
        boolean down = GLFW.glfwGetKey(handle, key) == GLFW.GLFW_PRESS;
        boolean wasDown = heldLastTick.contains(key);
        if (down && !wasDown) onPress.run();
        if (down) heldLastTick.add(key); else heldLastTick.remove(key);
    }

    private record Module_KeyCheck(int keyCode) {}

    private Iterable<Module_KeyCheck> collectBoundKeys() {
        var list = new java.util.ArrayList<Module_KeyCheck>();
        for (var m : FourCrispClient.getInstance().getModuleManager().getModules()) {
            if (m.getKeyCode() != GLFW.GLFW_KEY_UNKNOWN) list.add(new Module_KeyCheck(m.getKeyCode()));
        }
        return list;
    }
}
