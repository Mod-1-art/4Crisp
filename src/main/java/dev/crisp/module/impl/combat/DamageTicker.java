package dev.crisp.module.impl.combat;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.util.EntityUtil;
import net.minecraft.entity.player.PlayerEntity;

public class DamageTicker extends Module {
    private final BooleanSetting showPops  = addBool("Show Pops", true);
    private final BooleanSetting flashPop  = addBool("Flash On Pop", true);

    private float lastTargetHP = -1;
    private int   popCount     = 0;
    private long  lastPop      = 0;

    public DamageTicker() { super("Damage Ticker", "Tracks hit timing, damage dealt, and totem pops on target", Category.COMBAT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null) return;
            PlayerEntity target = EntityUtil.getNearestPlayer(10.0);
            if (target == null) { lastTargetHP = -1; return; }

            float currentHP = target.getHealth();
            if (lastTargetHP >= 0) {
                float delta = lastTargetHP - currentHP;
                // Totem pop: HP jumped up suddenly (from near-death)
                if (showPops.isEnabled() && currentHP > lastTargetHP + 10f) {
                    popCount++;
                    lastPop = System.currentTimeMillis();
                    FourCrispClient.LOGGER.info("[DamageTicker] TOTEM POP #{} on {} — HP: {:.1f} → {:.1f}",
                        popCount, target.getName().getString(), lastTargetHP, currentHP);
                }
                // Log damage dealt
                if (delta > 0.5f) {
                    FourCrispClient.LOGGER.debug("[DamageTicker] Hit for {:.1f} dmg | Target HP: {:.1f}", delta, currentHP);
                }
            }
            lastTargetHP = currentHP;
        });
    }

    public int getPopCount()   { return popCount; }
    public long getLastPop()   { return lastPop; }

    @Override public Grade getGrade() { return Grade.S; }
}
