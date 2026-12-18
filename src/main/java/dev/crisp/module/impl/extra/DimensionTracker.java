package dev.crisp.module.impl.extra;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.registry.RegistryKey;

public class DimensionTracker extends Module {
    private final BooleanSetting logConsole = addBool("Log to Console", true);
    private final Map<UUID, RegistryKey<World>> lastDimension = new HashMap<>();

    public DimensionTracker() {
        super("Dimension Tracker", "Tracks all dimension transitions for all players in render distance", Category.EXTRA);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            RegistryKey<World> currentDim = mc.world.getRegistryKey();

            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                RegistryKey<World> last = lastDimension.get(p.getUuid());
                if (last != null && !last.equals(currentDim)) {
                    if (logConsole.isEnabled()) {
                        FourCrispClient.LOGGER.info("[DimTracker] {} moved {} → {}",
                            p.getName().getString(),
                            last.getValue().getPath(),
                            currentDim.getValue().getPath());
                    }
                }
                lastDimension.put(p.getUuid(), currentDim);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
