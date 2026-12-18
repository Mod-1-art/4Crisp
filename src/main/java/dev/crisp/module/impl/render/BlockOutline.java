package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;

/** Drawing temporarily disabled — see dev.crisp.util.RenderUtil's class doc. */
public class BlockOutline extends Module {
    private final BooleanSetting items     = addBool("Items", true);
    private final BooleanSetting ores      = addBool("Ores", true);
    private final ColorSetting   itemColor = addColor("Item Color", 0xFFFFDD00);
    private final ColorSetting   oreColor  = addColor("Ore Color",  0xFF00FFAA);

    public BlockOutline() { super("Block Outline", "Highlights items/blocks (rendering pending 1.21.11 rework)", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        // Intentionally empty — see class doc comment above.
    }

    @Override public Grade getGrade() { return Grade.WIP; }
}
