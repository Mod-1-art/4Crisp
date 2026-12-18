package dev.crisp.module.impl.render;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
public class NameTags extends Module {
    private final BooleanSetting health   = addBool("Health Bar", true);
    private final BooleanSetting distance = addBool("Distance", true);
    private final BooleanSetting armor    = addBool("Armor", true);
    private final BooleanSetting ping     = addBool("Ping", true);
    public NameTags() { super("Prestige Nametags", "Premium nametags — health, distance, armor, ping", Category.RENDER); }
    @Override protected void onSubscribe(EventBus bus) {}
    public boolean showHealth()   { return health.isEnabled(); }
    public boolean showDistance() { return distance.isEnabled(); }
    public boolean showArmor()    { return armor.isEnabled(); }
    public boolean showPing()     { return ping.isEnabled(); }
    @Override public Grade getGrade() { return Grade.S; }
}
