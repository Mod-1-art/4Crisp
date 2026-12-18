package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
public class PacketFix extends Module {
    private int ticks;
    public PacketFix() { super("Packet Fix", "Stabilizes packets during intense combat or movement bursts", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.getNetworkHandler() == null) return;
            if (++ticks % 40 != 0) return;
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.isOnGround(), false));
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
