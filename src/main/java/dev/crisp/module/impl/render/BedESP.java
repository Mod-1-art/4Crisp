package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;

/** Drawing temporarily disabled — see dev.crisp.util.RenderUtil's class doc. */
public class BedESP extends Module {
    private final SliderSetting range = addSlider("Range", 50, 10, 128);
    private final ColorSetting  color = addColor("Color", 0xFFFF4466);

    public BedESP() { super("Bed ESP", "Highlights beds within range (rendering pending 1.21.11 rework)", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        // Intentionally empty — see class doc comment above.
    }

    @Override public Grade getGrade() { return Grade.WIP; }
}
