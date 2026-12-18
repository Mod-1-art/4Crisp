package dev.crisp.module.impl.aesthetic;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
public class ArrayList2 extends Module {
    private final ModeSetting    side     = addMode("Side", new String[]{"Right","Left"}, "Right");
    private final BooleanSetting gradient = addBool("Gradient Text", true);
    private final BooleanSetting shadow   = addBool("Drop Shadow", true);
    public ArrayList2() { super("ArrayList", "Animated gradient ArrayList with accent glow", Category.AESTHETIC); }
    @Override protected void onSubscribe(EventBus bus) {}
    public String getSide() { return side.getValue(); }
    public boolean isGradient() { return gradient.isEnabled(); }
    public boolean isShadow()   { return shadow.isEnabled(); }
    @Override public Grade getGrade() { return Grade.S; }
}
