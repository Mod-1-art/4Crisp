package dev.crisp.event.impl;
import dev.crisp.event.Event;
import net.minecraft.client.gui.DrawContext;
public class EventRender2D extends Event {
    private final DrawContext context;
    private final float tickDelta;
    public EventRender2D(DrawContext ctx, float td) { this.context = ctx; this.tickDelta = td; }
    public DrawContext getContext() { return context; }
    public float getTickDelta() { return tickDelta; }
}
