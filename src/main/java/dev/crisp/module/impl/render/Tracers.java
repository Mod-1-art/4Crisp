package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;

/**
 * Drawing temporarily disabled — see dev.crisp.util.RenderUtil's class doc
 * for the full explanation (1.21.11 removed the old Tessellator/BufferRenderer
 * world-line-drawing pattern; the real fix needs a RenderPipeline/RenderLayer
 * rework that's genuinely complex enough to need doing with real mappings in
 * front of someone, not guessed further here). Module still toggles correctly.
 */
public class Tracers extends Module {
    private final ModeSetting    target  = addMode("Target", new String[]{"Players","All","Items","Mobs"}, "Players");
    private final SliderSetting  opacity = addSlider("Opacity", 0.7, 0.1, 1.0);
    private final ColorSetting   color   = addColor("Color", 0xFF4C9EFF);

    public Tracers() { super("Tracers", "Draws lines from screen center to entities (rendering pending 1.21.11 rework)", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        // Intentionally empty — see class doc comment above.
    }

    @Override public Grade getGrade() { return Grade.WIP; }
}
