package dev.crisp.util;

import dev.crisp.client.FourCrispClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public class EntityUtil {
    public static PlayerEntity getNearestPlayer(double range) {
        var mc = FourCrispClient.mc();
        if (mc.world == null || mc.player == null) return null;
        return mc.world.getPlayers().stream()
            .filter(p -> p != mc.player && mc.player.distanceTo(p) <= range && p.isAlive())
            .min((a, b) -> Double.compare(mc.player.distanceTo(a), mc.player.distanceTo(b)))
            .orElse(null);
    }

    public static List<LivingEntity> getEntitiesInRange(double range, boolean throughWalls) {
        var mc = FourCrispClient.mc();
        List<LivingEntity> result = new ArrayList<>();
        if (mc.world == null || mc.player == null) return result;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le)) continue;
            if (e == mc.player) continue;
            if (!le.isAlive()) continue;
            if (mc.player.distanceTo(e) > range) continue;
            if (!throughWalls && !mc.player.canSee(e)) continue;
            result.add(le);
        }
        return result;
    }

    public static boolean isAlive(Entity e) {
        return e != null && !e.isRemoved() && (!(e instanceof LivingEntity le) || le.isAlive());
    }
}
