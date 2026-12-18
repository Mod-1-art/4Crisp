package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;

public class HighJump extends Module {
    private final SliderSetting boost = addSlider("Boost", 1.0, 0.1, 5.0);

    public HighJump() { super("High Jump", "Increases jump height", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            // 1.21.11: Input.jumping field replaced by playerInput.jump()
            if (mc.player.isOnGround() && mc.player.input.playerInput.jump()) {
                mc.player.addVelocity(0, boost.getValue() * 0.3, 0);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
