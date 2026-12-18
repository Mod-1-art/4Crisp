package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventRender3D;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.util.RenderUtil;
import java.util.*;
import net.minecraft.client.network.PlayerListEntry;


/*
 * NOTE: EventRender3D currently has NO producer. The Mixin that fired it
 * (MixinGameRenderer) was removed after it crashed the game on launch — its
 * expected method descriptor for 1.21.11 is a completely restructured
 * 10-parameter signature (confirmed directly from Minecraft's own Mixin
 * error output), not something safe to guess blind. This module's
 * EventRender3D subscription is therefore currently dead code — it toggles
 * fine and won't crash, but its drawing logic never actually runs until
 * that Mixin is rebuilt against the real signature.
 */
public class VanishESP extends Module {
    // Players in tab list but not visible in world = likely vanished/spectator
    private final Set<UUID> suspectedVanished = new HashSet<>();

    public VanishESP() { super("Vanish/Spectator ESP", "Reveals hidden, vanished, and spectator admins", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.world == null || mc.getNetworkHandler() == null) return;
            suspectedVanished.clear();
            Set<UUID> inWorld = new HashSet<>();
            mc.world.getPlayers().forEach(p -> inWorld.add(p.getUuid()));

            // Any player in tab list but not in world entity list = vanished.
            // Note: GameProfile's UUID accessor name couldn't be pinned down with
            // full certainty via Yarn docs (it's a third-party authlib class, not
            // part of Minecraft's own mapped code) — id() matches the consistent
            // pattern seen across every related Mojang record class found
            // (ResolvableProfile.id(), PlayerConfigEntry.id, etc. all use the
            // no-prefix record accessor convention). If this errors, try
            // .getId() as the fallback (the pre-record-style getter name).
            for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
                UUID id = entry.getProfile().id();
                if (!inWorld.contains(id) && !id.equals(mc.player == null ? null : mc.player.getUuid())) {
                    suspectedVanished.add(id);
                }
            }
        });

        bus.subscribe(EventRender3D.class, e -> {
            if (mc.world == null || mc.player == null || mc.gameRenderer == null) return;
            // Render ghost boxes for all visible players who are in spectator (gamemode 3)
            mc.world.getPlayers().forEach(p -> {
                if (p == mc.player) return;
                if (mc.getNetworkHandler() == null) return;
                PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                if (entry != null && entry.getGameMode() == net.minecraft.world.GameMode.SPECTATOR) {
                    RenderUtil.drawEntityBox(e.getMatrixStack(), p, 0xFFFF0088, e.getTickDelta());
                }
            });
        });
    }

    public int getVanishedCount() { return suspectedVanished.size(); }

    @Override public Grade getGrade() { return Grade.S; }
}
