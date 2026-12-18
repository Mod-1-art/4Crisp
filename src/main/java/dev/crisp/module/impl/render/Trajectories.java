package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;

/** Drawing temporarily disabled — see dev.crisp.util.RenderUtil's class doc. */
public class Trajectories extends Module {
    private final BooleanSetting pearls   = addBool("Pearls",   true);
    private final BooleanSetting arrows   = addBool("Arrows",   true);
    private final BooleanSetting tridents = addBool("Tridents", false);

    public Trajectories() { super("Trajectories", "Shows projectile paths (rendering pending 1.21.11 rework)", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        // Intentionally empty — see class doc comment above.
    }

    @Override public Grade getGrade() { return Grade.WIP; }
}
