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

public class MaceAura extends Module {
    private final SliderSetting  range       = addSlider("Range", 4.5, 1.0, 7.0);
    private final SliderSetting  smashHeight = addSlider("Smash Height", 5.0, 2.0, 15.0);
    private final BooleanSetting smashTiming = addBool("Smash Timing", true);
    private final BooleanSetting autoAscend  = addBool("Auto Ascend", true);
    private boolean ascending = false;
    private double ascendY   = 0;

    public MaceAura() { super("Mace Aura", "Strong mace aura with timed gravity smash attacks", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null) return;
        boolean hasMace = mc.player.getMainHandStack().getItem() == Items.MACE ||
                          mc.player.getOffHandStack().getItem() == Items.MACE;
        if (!hasMace) return;

        PlayerEntity target = EntityUtil.getNearestPlayer(range.getValue());
        if (target == null) { ascending = false; return; }

        float[] rots = RotationUtil.getRotations(target);
        mc.player.setYaw(rots[0]);
        mc.player.setPitch(rots[1]);

        if (autoAscend.isEnabled() && smashTiming.isEnabled()) {
            if (!ascending && mc.player.isOnGround()) {
                ascending = true;
                ascendY = mc.player.getY() + smashHeight.getValue();
            }
            if (ascending) {
                if (mc.player.getY() < ascendY) {
                    mc.player.getVelocity().add(0, 0.5, 0);
                } else {
                    ascending = false;
                    // Smash down
                    mc.interactionManager.attackEntity(mc.player, target);
                    mc.player.swingHand(Hand.MAIN_HAND);
                }
            }
        } else {
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }

    @Override public Grade getGrade() { return Grade.S; }
}
