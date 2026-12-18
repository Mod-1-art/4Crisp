package dev.crisp.module.impl.movement;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.module.setting.ModeSetting;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

public class NoFall extends Module {
    private final ModeSetting mode = addMode("Mode", new String[]{"PACKET", "VANILLA"}, "PACKET");
    private final SliderSetting fallThreshold = addSlider("Fall Threshold", 3.0, 1.0, 10.0);
    public NoFall() { super("No Fall", "Prevents all fall damage", Category.MOVEMENT); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (mode.is("VANILLA")) {
                mc.player.fallDistance = 0.0f;
            } else if (mc.player.fallDistance > fallThreshold.getValue() && mc.player.networkHandler != null) {
                mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                    mc.player.getEntityPos(), true, mc.player.horizontalCollision));
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
