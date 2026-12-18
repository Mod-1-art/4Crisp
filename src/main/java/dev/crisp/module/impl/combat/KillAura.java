package dev.crisp.module.impl.combat;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.RotationUtil;
import dev.crisp.util.EntityUtil;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Hand;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import java.util.Random;

public class KillAura extends Module {
    private final ModeSetting  mode      = addMode("Mode", new String[]{"Multi","Single","Closest","Switch"}, "Single");
    private final SliderSetting range    = addSlider("Range", 3.0, 1.0, 6.0);
    private final SliderSetting smoothSpeed = addSlider("Smooth Speed", 120, 1, 180);
    private final SliderSetting cooldown = addSlider("Cooldown", 12, 1, 40);
    private final BooleanSetting multiTarget = addBool("Multi-Target", false);
    private final BooleanSetting rotate  = addBool("Auto Rotate", true);
    private final BooleanSetting thruWalls= addBool("Through Walls", false);
    private final BooleanSetting friends  = addBool("Attack Friends", false);
    private final BooleanSetting randomize = addBool("Randomize Timing", true);
    private final BooleanSetting players = addBool("Players", true);
    private final BooleanSetting mobs = addBool("Mobs", true);
    private final SliderSetting maxTargets = addSlider("Max Targets", 1, 1, 5);

    private int cooldownTicks;
    private final Random rng = new Random();

    public KillAura() { super("Kill Aura", "Attacks nearby entities automatically", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> onTick());
    }

    @Override protected void onTick() {
        if (mc.player == null || mc.world == null) return;
        if (cooldownTicks > 0) {
            cooldownTicks--;
            if (cooldownTicks > 0) return;
        }

        List<LivingEntity> targets = EntityUtil.getEntitiesInRange(range.getValue(), thruWalls.isEnabled()).stream()
            .filter(entity -> entity instanceof PlayerEntity ? players.isEnabled() : mobs.isEnabled())
            .filter(entity -> !(entity instanceof PlayerEntity p &&
                !friends.isEnabled() && FourCrispClient.getInstance().getFriendManager().isFriend(p.getName().getString())))
            .filter(entity -> thruWalls.isEnabled() || mc.player.canSee(entity))
            .sorted(Comparator.comparingDouble(entity -> mc.player.distanceTo(entity)))
            .limit(multiTarget.isEnabled() ? maxTargets.getInt() : 1)
            .toList();
        if (targets.isEmpty()) return;
        for (LivingEntity target : targets) {
            float[] rots = RotationUtil.getRotations(target);
            if (rotate.isEnabled()) {
                mc.player.setYaw(rots[0]);
                mc.player.setPitch(rots[1]);
            }
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
        cooldownTicks = 12 + rng.nextInt(randomize.isEnabled() ? 3 : 1);
    }

    @Override public Grade getGrade() { return Grade.S; }
}
