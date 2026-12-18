package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import java.util.Random;
public class AntiAFK extends Module {
    private long lastAction = 0;
    private final Random rng = new Random();
    public AntiAFK() { super("Anti AFK", "Prevents AFK kicks with natural movement simulation", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (System.currentTimeMillis() - lastAction > 50000L) {
                // Small random yaw jitter to fool AFK detection
                mc.player.setYaw(mc.player.getYaw() + (rng.nextFloat() - 0.5f) * 2f);
                mc.player.setPitch(mc.player.getPitch() + (rng.nextFloat() - 0.5f) * 2f);
                mc.options.jumpKey.setPressed(rng.nextInt(4) == 0);
                mc.player.setSprinting(rng.nextBoolean());
                lastAction = System.currentTimeMillis();
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
