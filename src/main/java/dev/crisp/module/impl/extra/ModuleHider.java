package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import java.util.HashSet;
import java.util.Set;
public class ModuleHider extends Module {
    private final Set<String> hidden = new HashSet<>();
    public ModuleHider() { super("Module Hider", "Hides selected modules from ArrayList and ClickGUI", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {}
    public boolean isHidden(String name) { return hidden.contains(name); }
    public void hide(String name)   { hidden.add(name); }
    public void unhide(String name) { hidden.remove(name); }
    @Override public Grade getGrade() { return Grade.S; }
}
