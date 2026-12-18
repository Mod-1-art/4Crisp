package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventPacket;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;

public class AntiKnockback extends Module {
    private final SliderSetting reduction = addSlider("Reduction %", 80, 0, 100);

    public AntiKnockback() { super("Anti-Knockback", "Reduces incoming knockback from hits and explosions", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventPacket.class, e -> {
            if (e.getDirection() != EventPacket.Direction.RECEIVE) return;
            if (!(e.getPacket() instanceof EntityVelocityUpdateS2CPacket vel)) return;
            if (mc.player == null || vel.getEntityId() != mc.player.getId()) return;
            double factor = 1.0 - (reduction.getValue() / 100.0);
            if (factor <= 0.0) { e.cancel(); return; }
            var v = mc.player.getVelocity();
            mc.player.setVelocity(v.x * factor, v.y * factor, v.z * factor);
            e.cancel();
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
