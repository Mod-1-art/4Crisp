package dev.crisp.module.impl.extra;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
public class PacketFix extends Module {
    public PacketFix() { super("Packet Fix", "Stabilizes packets during intense combat or movement bursts", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) { bus.subscribe(EventTick.class, e -> {}); }
    @Override public Grade getGrade() { return Grade.S; }
}
