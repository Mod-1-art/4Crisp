package dev.crisp.event.impl;
import dev.crisp.event.Event;
import net.minecraft.client.util.math.MatrixStack;
public class EventRender3D extends Event {
    private final MatrixStack matrixStack;
    private final float tickDelta;
    public EventRender3D(MatrixStack ms, float td) { this.matrixStack = ms; this.tickDelta = td; }
    public MatrixStack getMatrixStack() { return matrixStack; }
    public float getTickDelta() { return tickDelta; }
}
