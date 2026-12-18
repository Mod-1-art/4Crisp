package dev.crisp.module.impl.aesthetic;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
public class FogRemover extends Module {
    public FogRemover() { super("Fog Remover", "Removes all fog and blind effects client-side", Category.AESTHETIC); }
    @Override protected void onSubscribe(EventBus bus) {}
    @Override public Grade getGrade() { return Grade.S; }
}
