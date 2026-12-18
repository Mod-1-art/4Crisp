package dev.crisp.module.impl.extra;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class BaseShieldNotifier extends Module {
    private final SliderSetting  alertRadius  = addSlider("Alert Radius chunks", 5, 1, 20);
    private final BooleanSetting autoPanic    = addBool("Auto Panic on Breach", false);

    private final List<Vec3d> watchedCoords = new ArrayList<>();

    public BaseShieldNotifier() {
        super("Base Shield Notifier", "Alerts instantly if any player enters range of your stored base coords", Category.EXTRA);
    }

    @Override protected void onEnable() {
        // Add current position as a watched coord by default
        if (mc.player != null) watchedCoords.add(mc.player.getEntityPos());
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null || watchedCoords.isEmpty()) return;
            double alertDist = alertRadius.getValue() * 16;

            for (Vec3d base : watchedCoords) {
                for (PlayerEntity p : mc.world.getPlayers()) {
                    if (p == mc.player) continue;
                    double dist = p.getEntityPos().distanceTo(base);
                    if (dist <= alertDist) {
                        FourCrispClient.LOGGER.warn("[BaseShield] BREACH! {} is {:.0f}m from your base at {}",
                            p.getName().getString(), dist, base);
                        if (autoPanic.isEnabled()) {
                            // Trigger self-destruct module
                            FourCrispClient.getInstance().getModuleManager().getModules().forEach(m -> {
                                if (m.isEnabled() && !(m instanceof BaseShieldNotifier)) m.setEnabled(false);
                            });
                        }
                    }
                }
            }
        });
    }

    public void addBase(Vec3d pos) { watchedCoords.add(pos); }

    @Override public Grade getGrade() { return Grade.S; }
}
