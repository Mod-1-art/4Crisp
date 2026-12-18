package dev.crisp.module.impl.render;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
public class XRay extends Module {
    private final BooleanSetting diamonds    = addBool("Diamonds", true);
    private final BooleanSetting netherite   = addBool("Netherite", true);
    private final BooleanSetting emeralds    = addBool("Emeralds", false);
    private final BooleanSetting antiFalse   = addBool("Anti False-Positive", true);
    public XRay() { super("X-Ray / Ore ESP", "Highlights real ores through terrain. Anti-cheat resistant.", Category.RENDER); }
    @Override protected void onEnable()  { if (mc.worldRenderer != null) mc.worldRenderer.reload(); }
    @Override protected void onDisable() { if (mc.worldRenderer != null) mc.worldRenderer.reload(); }
    @Override protected void onSubscribe(EventBus bus) {}
    public boolean isDiamond()   { return diamonds.isEnabled(); }
    public boolean isNetherite() { return netherite.isEnabled(); }
    @Override public Grade getGrade() { return Grade.S; }
}
