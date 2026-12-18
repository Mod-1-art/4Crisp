package dev.crisp.client;

import dev.crisp.event.bus.EventBus;
import dev.crisp.module.ModuleManager;
import dev.crisp.config.ConfigManager;
import dev.crisp.gui.clickgui.ClickGUI;
import dev.crisp.gui.hud.HudManager;
import dev.crisp.util.FriendManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FourCrispClient implements ClientModInitializer {

    public static final String MOD_NAME    = "4Crisp";
    public static final String MOD_VERSION = "2.1.0";
    public static final Logger LOGGER      = LoggerFactory.getLogger(MOD_NAME);

    // Singleton
    private static FourCrispClient INSTANCE;
    public static FourCrispClient getInstance() { return INSTANCE; }

    // Core systems
    private EventBus     eventBus;
    private ModuleManager moduleManager;
    private ConfigManager configManager;
    private ClickGUI      clickGUI;
    private HudManager    hudManager;
    private FriendManager friendManager;
    private KeyInputManager keyInputManager;

    @Override
    public void onInitializeClient() {
        INSTANCE = this;
        LOGGER.info("[4Crisp] Initializing v{}", MOD_VERSION);

        eventBus     = new EventBus();
        friendManager= new FriendManager();
        moduleManager= new ModuleManager(eventBus);
        hudManager   = new HudManager();
        clickGUI     = new ClickGUI(moduleManager);
        configManager= new ConfigManager(moduleManager);

        // Load saved config
        configManager.load();

        // Mixin-free keybind detection — replaces the old MixinKeyboard, which
        // crashed on launch due to a 1.21.11 input-system restructure. See
        // KeyInputManager's class doc for the full explanation.
        keyInputManager = new KeyInputManager();
        keyInputManager.register();

        // Tick event — dispatch to modules
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;
            eventBus.post(new dev.crisp.event.impl.EventTick());
        });

        // HUD rendering — the callback already hands us the RenderTickCounter,
        // so HudManager no longer needs to fetch its own via mc.getRenderTickCounter()
        // (that call site was the source of a 1.21.11 compile error; passing the
        // instance through directly sidesteps needing to guess its exact API shape).
        HudRenderCallback.EVENT.register((drawContext, tickDeltaManager) -> {
            hudManager.render(drawContext, tickDeltaManager);
        });

        LOGGER.info("[4Crisp] Loaded {} modules across {} categories",
            moduleManager.getModules().size(),
            dev.crisp.module.category.Category.values().length);
    }

    // ── Getters ───────────────────────────────────────────────
    public EventBus      getEventBus()      { return eventBus; }
    public ModuleManager getModuleManager() { return moduleManager; }
    public ConfigManager getConfigManager() { return configManager; }
    public ClickGUI      getClickGUI()      { return clickGUI; }
    public HudManager    getHudManager()    { return hudManager; }
    public FriendManager getFriendManager() { return friendManager; }
    public KeyInputManager getKeyInputManager() { return keyInputManager; }

    // Convenience shortcut
    public static MinecraftClient mc() { return MinecraftClient.getInstance(); }
}
