package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventPacket;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

public class Blink extends Module {
    private final SliderSetting duration = addSlider("Duration (s)", 2.0, 0.5, 10.0);
    private final Deque<EventPacket> held = new ArrayDeque<>();
    private long startTime = 0;

    public Blink() { super("Blink", "Holds movement packets then releases them all at once", Category.MOVEMENT); }

    @Override protected void onEnable()  { startTime = System.currentTimeMillis(); held.clear(); }
    @Override protected void onDisable() {
        if (mc.player != null && mc.player.networkHandler != null) {
            held.forEach(e -> mc.player.networkHandler.sendPacket(e.getPacket()));
        }
        held.clear();
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventPacket.class, e -> {
            if (e.getDirection() != EventPacket.Direction.SEND) return;
            if (!(e.getPacket() instanceof PlayerMoveC2SPacket)) return;
            e.cancel();
            held.add(e);
            if (held.size() > 1000) setEnabled(false); // safety cap
            if (System.currentTimeMillis() - startTime >= (long)(duration.getFloat() * 1000)) setEnabled(false);
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
