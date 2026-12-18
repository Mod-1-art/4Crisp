package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import java.util.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Trail TRACKING (data collection) works fully — only the drawing half is
 * disabled. See dev.crisp.util.RenderUtil's class doc for why: 1.21.11 removed
 * the old Tessellator/BufferRenderer world-line-drawing pattern, and the real
 * replacement needs a RenderPipeline/RenderLayer rework too involved to guess
 * safely here. The trails Map below is fully populated and ready to draw once
 * that rendering rework lands — nothing here needs to change except adding
 * the draw call back.
 */
public class Breadcrumbs extends Module {
    private final SliderSetting  trailLength = addSlider("Trail Length", 200, 20, 500);
    private final BooleanSetting fade        = addBool("Fade Over Time", true);
    private final Map<UUID, Deque<Vec3d>> trails = new HashMap<>();

    public Breadcrumbs() { super("Breadcrumbs", "Tracks player movement trails (rendering pending 1.21.11 rework)", Category.RENDER); }

    @Override protected void onDisable() { trails.clear(); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.world == null || mc.player == null) return;
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                trails.computeIfAbsent(p.getUuid(), k -> new ArrayDeque<>()).addLast(p.getEntityPos());
                Deque<Vec3d> trail = trails.get(p.getUuid());
                while (trail.size() > trailLength.getInt()) trail.pollFirst();
            }
            trails.keySet().removeIf(id -> mc.world.getPlayers().stream().noneMatch(p -> p.getUuid().equals(id)));
        });
        // Drawing intentionally omitted — see class doc comment above.
    }

    public Map<UUID, Deque<Vec3d>> getTrails() { return trails; }

    @Override public Grade getGrade() { return Grade.WIP; }
}
