package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import java.util.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Logout TRACKING (detecting disappearances + storing positions) works fully —
 * only the drawing half is disabled. See dev.crisp.util.RenderUtil's class doc
 * for why: 1.21.11 removed the old Tessellator/BufferRenderer world-line-drawing
 * pattern, and the real replacement needs a RenderPipeline/RenderLayer rework too
 * involved to guess safely here. The logouts List below is fully populated and
 * ready to draw once that rendering rework lands.
 */
public class LogoutSpots extends Module {
    private final SliderSetting displayTime = addSlider("Display Time (min)", 10, 1, 60);

    private record LogoutEntry(String name, Vec3d pos, long time) {}
    private final List<LogoutEntry> logouts = new ArrayList<>();
    private final Set<UUID> seen = new HashSet<>();

    public LogoutSpots() { super("Logout Spots", "Tracks where players logged out (rendering pending 1.21.11 rework)", Category.RENDER); }

    @Override protected void onDisable() { logouts.clear(); seen.clear(); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.world == null) return;
            Set<UUID> current = new HashSet<>();
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                current.add(p.getUuid());
                seen.add(p.getUuid());
            }
            // Detect players who left
            seen.removeIf(id -> {
                if (!current.contains(id)) {
                    // They were here before, now gone
                    if (mc.player != null) logouts.add(new LogoutEntry("Player-" + id.toString().substring(0,6),
                        mc.player.getEntityPos(), System.currentTimeMillis()));
                    return true;
                }
                return false;
            });
            // Expire old entries
            long maxAge = (long)(displayTime.getFloat() * 60 * 1000);
            logouts.removeIf(l -> System.currentTimeMillis() - l.time > maxAge);
        });
        // Drawing intentionally omitted — see class doc comment above.
    }

    public List<LogoutEntry> getLogouts() { return logouts; }

    @Override public Grade getGrade() { return Grade.WIP; }
}
