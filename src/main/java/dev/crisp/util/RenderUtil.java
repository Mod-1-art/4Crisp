package dev.crisp.util;

import net.minecraft.entity.Entity;
import net.minecraft.client.util.math.MatrixStack;

/**
 * drawEntityBox is currently a SAFE NO-OP.
 *
 * 1.21.11 replaced the old Tessellator.begin() + BufferRenderer.drawWithGlobalProgram()
 * world-space line drawing pattern entirely (confirmed via a FabricMC GitHub discussion
 * titled "1.21.5 BufferRenderer is completely gone?" — the rewrite landed around 1.21.5
 * and is still the architecture in 1.21.11). The real replacement requires a registered
 * RenderPipeline + RenderLayer consumed through VertexConsumerProvider — a genuinely
 * deep rendering-engine change, not a simple rename.
 *
 * I found a real, in-progress GitHub PR (FoundationGames/EnhancedBlockEntities#321)
 * explicitly titled "[WIP/Draft] MC 26.2 port — rendering overhaul makes this non-trivial",
 * where an experienced Fabric developer spent ~8 hours on this exact class of problem and
 * still only produced a draft, not a working port. That's a strong signal this needs to be
 * done carefully with the real mappings in front of someone, not guessed further here.
 *
 * All ESP/Tracers/Breadcrumbs/BedESP/BlockOutline/LogoutSpots/Trajectories modules call
 * through this method or do their own version of the same pattern — they're all currently
 * safe no-ops so the rest of the mod builds and runs. Toggling them in the ClickGUI does
 * nothing visually yet, but does not crash or break anything else.
 *
 * TO FIX PROPERLY: implement a RenderPipeline/RenderLayer (see Fabric's own
 * "Basic Rendering Concepts" doc for 1.21.11, and the "1.21.5 BufferRenderer is
 * completely gone?" GitHub discussion for the concrete replacement pattern), then
 * draw through VertexConsumerProvider.getBuffer(layer) instead of raw Tessellator.
 */
public class RenderUtil {
    public static void drawEntityBox(MatrixStack matrices, Entity entity, int color, float delta) {
        // Intentionally empty — see class doc comment above.
    }
}
