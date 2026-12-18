package dev.crisp.module.impl.render;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.SliderSetting;
public class Fullbright extends Module {
    private final SliderSetting gamma = addSlider("Gamma", 10.0, 1.0, 10.0);
    private double savedGamma = 1.0;
    public Fullbright() { super("Fullbright", "Removes all darkness — full gamma override", Category.RENDER); }
    @Override protected void onEnable()  { if (mc.options != null) { savedGamma = mc.options.getGamma().getValue(); mc.options.getGamma().setValue(gamma.getValue()); } }
    @Override protected void onDisable() { if (mc.options != null) mc.options.getGamma().setValue(savedGamma); }
    @Override protected void onSubscribe(EventBus bus) { bus.subscribe(EventTick.class, e -> { if (mc.options != null) mc.options.getGamma().setValue(gamma.getValue()); }); }
    @Override public Grade getGrade() { return Grade.S; }
}
