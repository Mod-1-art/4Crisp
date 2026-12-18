package dev.crisp.module.impl.combat;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.EntityUtil;
import dev.crisp.util.RotationUtil;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;

public class AutoHeightBomb extends Module {
    private final SliderSetting  targetHeight = addSlider("Target Height", 8.0, 3.0, 25.0);
    private final BooleanSetting autoRelease  = addBool("Auto Release", true);
    private final BooleanSetting voidSafe     = addBool("Void Safe", true);
    private boolean ascending = false;
    private double peakY = 0;

    public AutoHeightBomb() { super("Auto Height Bomb", "Launches upward and releases perfect gravity smash at max damage height", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) { bus.subscribe(EventTick.class, e -> onTick()); }

    @Override protected void onTick() {
        if (mc.player == null) return;
        boolean hasMace = mc.player.getMainHandStack().getItem() == Items.MACE;
        if (!hasMace) return;
        PlayerEntity target = EntityUtil.getNearestPlayer(10.0);
        if (target == null) { ascending = false; return; }

        double neededY = target.getY() + targetHeight.getValue();
        if (voidSafe.isEnabled() && neededY > 320) return;

        if (!ascending && mc.player.isOnGround()) {
            ascending = true;
            peakY = neededY;
        }
        if (ascending) {
            if (mc.player.getY() < peakY) {
                mc.player.addVelocity(0, 0.65, 0);
            } else if (autoRelease.isEnabled()) {
                ascending = false;
                float[] rots = RotationUtil.getRotations(target);
                mc.player.setYaw(rots[0]); mc.player.setPitch(90);
                mc.interactionManager.attackEntity(mc.player, target);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }
    }
    @Override public Grade getGrade() { return Grade.S; }
}
