package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.SliderSetting;

public class LongJump extends Module {
    private final SliderSetting forwardBoost = addSlider("Boost", 0.3, 0.1, 0.55);
    private final SliderSetting jumpHeight = addSlider("Height", 0.4, 0.1, 1.0);
    private final BooleanSetting onlyForward = addBool("Only Forward", true);
    private boolean jumped = false;

    public LongJump() { super("Long Jump", "Jump much further horizontally", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            if (!mc.player.isOnGround()) return;
            jumped = false;
            var input = mc.player.input.playerInput;
            boolean hasForwardInput = input.forward() || (!onlyForward.isEnabled()
                && (input.backward() || input.left() || input.right()));
            if (!jumped && hasForwardInput) {
                mc.player.jump();
                jumped = true;
                double yaw = Math.toRadians(mc.player.getYaw());
                mc.player.setVelocity(-Math.sin(yaw) * forwardBoost.getValue(), jumpHeight.getValue(),
                    Math.cos(yaw) * forwardBoost.getValue());
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
