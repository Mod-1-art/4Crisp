package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
public class AntiDesync extends Module {
    private long lastSync = 0;
    public AntiDesync() { super("Anti Desync", "Periodically corrects position/inventory desync with server", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.getNetworkHandler() == null) return;
            if (System.currentTimeMillis() - lastSync > 5000) {
                mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.isOnGround(), false));
                lastSync = System.currentTimeMillis();
            }
        });
    }
    @Override public Grade getGrade() { return Grade.A; }
}
