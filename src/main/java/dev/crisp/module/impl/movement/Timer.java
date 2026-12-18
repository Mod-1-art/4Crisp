package dev.crisp.module.impl.movement;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;

/**
 * This previously had a static initializer using raw Java reflection
 * (MinecraftClient.class.getDeclaredField("renderTickCounter")) to grab a
 * field that was NEVER ACTUALLY USED anywhere in the class — pure dead code.
 *
 * That reflection call is exactly what caused the game to crash on launch:
 * reflecting into an obfuscated class like MinecraftClient forces the JVM to
 * eagerly resolve the declared types of its fields, which triggered loading
 * the Keyboard class early — hitting its broken Mixin transform (see
 * MixinKeyboard's removal) and crashing the entire game, all to set a field
 * that was never read. Removed entirely; nothing was lost functionally since
 * it was dead code to begin with.
 *
 * getMultiplier() is still exposed for whatever future Mixin eventually
 * implements real timer-speed control properly.
 */
public class Timer extends Module {
    private final SliderSetting mult = addSlider("Multiplier", 1.0, 0.1, 10.0);

    public Timer() { super("Timer", "Adjusts client-side tick rate for all movement (pending proper Mixin implementation)", Category.MOVEMENT); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            // Timer speed application needs a proper Mixin on the real tick-rate
            // mechanism — not implemented yet. Module toggles safely as a no-op.
        });
    }

    public float getMultiplier() { return mult.getFloat(); }

    @Override public Grade getGrade() { return Grade.WIP; }
}
