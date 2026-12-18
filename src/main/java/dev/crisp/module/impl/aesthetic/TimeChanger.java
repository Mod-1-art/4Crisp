package dev.crisp.module.impl.aesthetic;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
public class TimeChanger extends Module {
    private final SliderSetting time = addSlider("Time", 6000, 0, 24000);
    public TimeChanger() { super("Time Changer", "Forces client-side time of day", Category.AESTHETIC); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            // ROOT CAUSE FOUND: setTimeOfDay(long) was never on ClientWorld
            // itself — it lives on the inner class ClientWorld.Properties,
            // confirmed via the exact mapping signature across 1.21.1, 1.21.5,
            // and 1.21+build.9: "named setTimeOfDay
            // Lnet/minecraft/client/world/ClientWorld$Properties;setTimeOfDay(J)V".
            // ClientWorld.getLevelProperties() returns that Properties object
            // directly (confirmed stable back to 1.16.4), which is the real,
            // correct path.
            if (mc.world != null) {
                mc.world.getLevelProperties().setTimeOfDay(time.getInt());
            }
        });
    }
    @Override public Grade getGrade() { return Grade.S; }
}
