package dev.crisp.gui.clickgui;

import dev.crisp.gui.clickgui.panel.ModulePanel;
import dev.crisp.module.ModuleManager;
import dev.crisp.module.category.Category;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class ClickGUI extends Screen {

    private final List<ModulePanel> panels = new ArrayList<>();
    private static final int PANEL_WIDTH = 150;
    private static final int PANEL_GAP = 8;
    private static final int PANEL_STEP = PANEL_WIDTH + PANEL_GAP;
    private static final int VISIBLE_COLUMNS = 3;
    private static final int PANEL_TOP = 40;
    private static final int HEADER_HEIGHT = 20;
    private int horizontalOffset;

    public ClickGUI(ModuleManager manager) {
        super(Text.literal("4Crisp ClickGUI"));
        for (Category cat : Category.values()) {
            panels.add(new ModulePanel(cat, manager.getByCategory(cat), 0, PANEL_TOP));
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        var textRenderer = MinecraftClient.getInstance().textRenderer;
        if (textRenderer == null) return;
        ctx.fill(0, 0, width, height, 0xCC08080B);
        ctx.fill(0, 0, width, 30, 0xE81A1A20);
        ctx.drawText(textRenderer, "4Crisp", 8, 10, 0xFFFFFFFF, true);
        String hint = "Right Shift to close";
        ctx.drawText(textRenderer, hint, width - textRenderer.getWidth(hint) - 8, 10, 0xFF707078, false);

        int viewportWidth = Math.min(width, VISIBLE_COLUMNS * PANEL_STEP - PANEL_GAP);
        int panelHeight = Math.min(360, Math.max(HEADER_HEIGHT, height - PANEL_TOP - 8));
        int contentWidth = Math.max(0, panels.size() * PANEL_STEP - PANEL_GAP);
        horizontalOffset = Math.max(0, Math.min(horizontalOffset, contentWidth - viewportWidth));
        ctx.enableScissor(0, PANEL_TOP, viewportWidth, PANEL_TOP + panelHeight);
        for (int i = 0; i < panels.size(); i++) {
            ModulePanel panel = panels.get(i);
            panel.setX(i * PANEL_STEP - horizontalOffset);
            panel.setVisibleHeight(panelHeight);
            panel.render(ctx, mx, my, delta);
        }
        ctx.disableScissor();

        super.render(ctx, mx, my, delta);
    }

    // 1.21.11 reworked mouse input around the Click record (x, y, button via
    // click.buttonInfo()/click.button()) instead of raw (double,double,int)
    // parameters. We unpack Click here at the override boundary and keep
    // ModulePanel's internal API on plain primitives — it isn't itself a
    // Screen/ParentElement, so it doesn't need to match the new signature.
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int viewportWidth = Math.min(width, VISIBLE_COLUMNS * PANEL_STEP - PANEL_GAP);
        if (click.x() > viewportWidth) return super.mouseClicked(click, doubled);
        for (ModulePanel p : panels) if (p.mouseClicked(click.x(), click.y(), click.button())) return true;
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        for (ModulePanel p : panels) if (p.mouseDragged(click.x(), click.y(), click.button(), dx, dy)) return true;
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hScroll, double vScroll) {
        int viewportWidth = Math.min(width, VISIBLE_COLUMNS * PANEL_STEP - PANEL_GAP);
        int panelHeight = Math.min(360, Math.max(HEADER_HEIGHT, height - PANEL_TOP - 8));
        if (mx >= 0 && mx <= viewportWidth && my >= PANEL_TOP && my <= PANEL_TOP + panelHeight) {
            if (hScroll != 0) {
                scrollHorizontally(hScroll, viewportWidth);
                return true;
            }
            for (ModulePanel panel : panels) if (panel.mouseScrolled(mx, my, vScroll)) return true;
            if (my <= PANEL_TOP + HEADER_HEIGHT) {
                scrollHorizontally(vScroll, viewportWidth);
                return true;
            }
        }
        for (ModulePanel p : panels) if (p.mouseScrolled(mx, my, vScroll)) return true;
        return false;
    }

    private void scrollHorizontally(double wheel, int viewportWidth) {
        int contentWidth = Math.max(0, panels.size() * PANEL_STEP - PANEL_GAP);
        horizontalOffset = Math.max(0, Math.min(contentWidth - viewportWidth,
            horizontalOffset - (int) Math.signum(wheel) * PANEL_STEP));
    }

    @Override
    public boolean mouseReleased(Click click) {
        for (ModulePanel p : panels) p.mouseReleased();
        return super.mouseReleased(click);
    }

    @Override public boolean shouldPause()       { return false; }
    @Override public boolean shouldCloseOnEsc()  { return true; }
}
