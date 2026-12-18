package dev.crisp.module.impl.aesthetic;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
public class HUDModule extends Module {
    public HUDModule() { super("HUDModule", "HUDModule aesthetic module", Category.AESTHETIC); }
    @Override protected void onSubscribe(EventBus bus) {}
    @Override public Grade getGrade() { return Grade.S; }
}
