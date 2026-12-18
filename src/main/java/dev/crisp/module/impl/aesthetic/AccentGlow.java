package dev.crisp.module.impl.aesthetic;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
public class AccentGlow extends Module {
    private final SliderSetting intensity = addSlider("Intensity", 4, 1, 10);
    public AccentGlow() { super("Accent Glow", "Adds accent color glow to active module highlights", Category.AESTHETIC); }
    @Override protected void onSubscribe(EventBus bus) {}
    @Override public Grade getGrade() { return Grade.S; }
}
