package dev.crisp.module.impl.aesthetic;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
public class Watermark extends Module {
    private final ModeSetting    style   = addMode("Style", new String[]{"Minimal","Bold","Gradient","Shadow"}, "Gradient");
    private final SliderSetting  opacity = addSlider("Opacity", 0.9, 0.1, 1.0);
    public Watermark() { super("Watermark", "Premium customizable client watermark", Category.AESTHETIC); }
    @Override protected void onSubscribe(EventBus bus) {}
    @Override public Grade getGrade() { return Grade.S; }
}
