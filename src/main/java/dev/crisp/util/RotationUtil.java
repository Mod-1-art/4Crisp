package dev.crisp.util;

import dev.crisp.client.FourCrispClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

public class RotationUtil {
    public static float[] getRotations(Entity target) {
        return getRotations(target.getX(), target.getY() + target.getStandingEyeHeight() / 2, target.getZ());
    }

    public static float[] getRotations(double x, double y, double z) {
        var player = FourCrispClient.mc().player;
        if (player == null) return new float[]{0, 0};
        Vec3d eyePos = player.getEyePos();
        double dx = x - eyePos.x;
        double dy = y - eyePos.y;
        double dz = z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        float yaw   = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90);
        float pitch = (float)(-Math.toDegrees(Math.atan2(dy, dist)));
        return new float[]{yaw, pitch};
    }

    public static float[] interpolate(float[] from, float[] to, float factor) {
        return new float[]{
            from[0] + (to[0] - from[0]) * factor,
            from[1] + (to[1] - from[1]) * factor
        };
    }
}
