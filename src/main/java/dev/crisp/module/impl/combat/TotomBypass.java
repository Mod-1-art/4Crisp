package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.EntityUtil;
import dev.crisp.util.RotationUtil;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;

public class TotomBypass extends Module {
    private final SliderSetting aggression = addSlider("Aggression", 5, 1, 10);
    private long lastHit = 0;

    public TotomBypass() { super("Totem Bypass", "Rapid hits to drain enemy totem, then heavy hit for the kill", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(5.0);
            if (target == null) return;
            // Calculate delay based on aggression — higher = faster hits to force totem pop
            long delay = Math.max(50, 500 - aggression.getInt() * 40L);
            if (System.currentTimeMillis() - lastHit < delay) return;
            float[] rots = RotationUtil.getRotations(target);
            mc.player.setYaw(rots[0]); mc.player.setPitch(rots[1]);
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
            lastHit = System.currentTimeMillis();
        });
    }

    @Override public Grade getGrade() { return Grade.B; }
}
