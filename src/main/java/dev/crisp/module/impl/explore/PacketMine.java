package dev.crisp.module.impl.explore;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.util.math.Direction;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
public class PacketMine extends Module {
    private final SliderSetting speed = addSlider("Speed", 7, 1, 10);
    public PacketMine() { super("Packet Mine+", "Faster packet-based block mining", Category.EXPLORE); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.crosshairTarget == null) return;
            if (!(mc.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult bhr)) return;
            if (mc.player.isCreative()) return;
            var pos = bhr.getBlockPos();
            if (mc.getNetworkHandler() != null && speed.getInt() >= 8) {
                mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(
                    PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, pos, Direction.DOWN, 0));
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
