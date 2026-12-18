package dev.crisp.module.impl.combat;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import java.util.*;
import net.minecraft.entity.player.PlayerEntity;

public class CombatLogDetector extends Module {
    private final Map<UUID, Long> trackedPlayers = new HashMap<>();
    private final Set<UUID> alerted = new HashSet<>();

    public CombatLogDetector() { super("Combat Log Detector", "Alerts when a player disappears mid-combat (combat-log)", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            Set<UUID> currentUUIDs = new HashSet<>();
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                UUID id = p.getUuid();
                currentUUIDs.add(id);
                // Track last seen time and combat status
                boolean inCombat = mc.player.distanceTo(p) < 20 && p.hurtTime > 0;
                if (inCombat) trackedPlayers.put(id, System.currentTimeMillis());
            }

            // Check for missing players who were recently in combat
            trackedPlayers.entrySet().removeIf(entry -> {
                UUID id = entry.getKey();
                long lastCombat = entry.getValue();
                if (!currentUUIDs.contains(id) && System.currentTimeMillis() - lastCombat < 5000) {
                    if (!alerted.contains(id)) {
                        alerted.add(id);
                        FourCrispClient.LOGGER.info("[4Crisp] COMBAT LOG DETECTED: Player {} logged out mid-fight!", id);
                        // In real impl: trigger HUD notification
                    }
                    return true;
                }
                return !currentUUIDs.contains(id);
            });
            alerted.removeIf(id -> !trackedPlayers.containsKey(id));
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
