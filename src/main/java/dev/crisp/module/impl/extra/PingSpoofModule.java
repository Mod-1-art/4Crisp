package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
public class PingSpoofModule extends Module {
    private final SliderSetting fakePing = addSlider("Fake Ping ms", 42, 1, 999);
    public PingSpoofModule() { super("Ping Spoof", "Adjusts your displayed ping to any value", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {}
    public int getFakePing() { return fakePing.getInt(); }
    @Override public Grade getGrade() { return Grade.A; }
}
