package dev.crisp.module.impl.explore;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

public class AutoReconnect extends Module {
    private final SliderSetting delay = addSlider("Delay (s)", 3, 1, 10);
    private long disconnectTime = -1;
    private ServerInfo lastServer;
    private boolean tickHookRegistered;

    public AutoReconnect() {
        super("Auto Reconnect", "Rejoins the last server automatically after disconnect", Category.EXPLORE);
    }

    @Override protected void onEnable() {
        if (mc.getCurrentServerEntry() != null) lastServer = mc.getCurrentServerEntry();
        if (tickHookRegistered) return;
        tickHookRegistered = true;
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!isEnabled()) return;
            if (client.getCurrentServerEntry() != null) lastServer = client.getCurrentServerEntry();
            if (!(client.currentScreen instanceof DisconnectedScreen)) {
                disconnectTime = -1;
                return;
            }
            if (disconnectTime < 0) disconnectTime = System.currentTimeMillis();
            if (lastServer == null || System.currentTimeMillis() - disconnectTime < delay.getInt() * 1000L) return;

            disconnectTime = Long.MAX_VALUE;
            ConnectScreen.connect(new TitleScreen(), client, ServerAddress.parse(lastServer.address),
                lastServer, false, null);
        });
    }

    @Override protected void onDisable() { disconnectTime = -1; }
    @Override public Grade getGrade() { return Grade.S; }
}
