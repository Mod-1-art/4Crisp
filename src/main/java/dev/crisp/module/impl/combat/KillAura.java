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

        List<LivingEntity> targets = EntityUtil.getEntitiesInRange(range.getValue(), thruWalls.isEnabled());
        if (targets.isEmpty()) return;

        List<LivingEntity> validTargets = targets.stream()
            .filter(e -> e != mc.player)
            .filter(e -> !(e instanceof PlayerEntity p &&
                !friends.isEnabled() && FourCrispClient.getInstance().getFriendManager().isFriend(p.getName().getString())))
            .sorted(Comparator.comparingDouble(e -> mc.player.distanceTo(e)))
            .toList();
        if (validTargets.isEmpty()) return;
        if (!multiTarget.isEnabled()) validTargets = List.of(validTargets.get(0));

        for (LivingEntity target : validTargets) {
            if (rotate.isEnabled()) {
                float[] rots = RotationUtil.getRotations(target);
                float factor = Math.min(1.0f, smoothSpeed.getFloat() / 180.0f);
                mc.player.setYaw(mc.player.getYaw() + net.minecraft.util.math.MathHelper.wrapDegrees(rots[0] - mc.player.getYaw()) * factor);
                mc.player.setPitch(mc.player.getPitch() + (rots[1] - mc.player.getPitch()) * factor);
            }
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
        cooldownTicks = cooldown.getInt() + (randomize.isEnabled() ? rng.nextInt(2) : 0);
    }

    @Override public Grade getGrade() { return Grade.S; }
}
