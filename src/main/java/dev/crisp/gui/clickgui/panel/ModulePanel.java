package dev.crisp.gui.clickgui.panel;

import dev.crisp.gui.clickgui.component.ModuleButton;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class ModulePanel {
    private final Category category;
    private final List<ModuleButton> buttons = new ArrayList<>();
    private int x, y;
    private int visibleHeight = 360;
    private int scrollOffset = 0;
    private boolean collapsed = false;
    private boolean dragging  = false;
    private float dragOffX, dragOffY;

    private static final int W        = 150;
    private static final int HEADER_H = 20;
    private static final int PANEL_BG = 0xE0101014;
    private static final int HEADER_BG = 0xE81A1A20;
    private static final int ACCENT = 0xFFFFFFFF;

    public ModulePanel(Category cat, List<Module> modules, int x, int y) {
        this.category = cat; this.x = x; this.y = y;
        for (Module m : modules) buttons.add(new ModuleButton(m, x, y, W));
    }

    public void setX(int x) { this.x = x; }
    public void setVisibleHeight(int height) {
        this.visibleHeight = Math.min(getDesiredHeight(), Math.min(360, Math.max(HEADER_H, height)));
    }
    public int getDesiredHeight() { return Math.min(360, HEADER_H + totalModuleHeight()); }

    public void render(DrawContext ctx, int mx, int my, float delta) {
        int ix = x, iy = y;
        var tr = MinecraftClient.getInstance().textRenderer;
        if (tr == null) return;

        int renderedHeight = collapsed ? HEADER_H : visibleHeight;
        fillRounded(ctx, ix, iy, W, renderedHeight, 6, PANEL_BG);
        fillRounded(ctx, ix, iy, W, HEADER_H, 6, HEADER_BG);
        ctx.drawText(tr, category.getIcon() + "  " + category.getName(),
            ix + 7, iy + 6, ACCENT, true);
        ctx.drawText(tr, collapsed ? "▶" : "▼",
            ix + W - 13, iy + 6, 0xFF707078, false);

        if (!collapsed) {
            int totalH = totalModuleHeight();
            scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, totalH - (visibleHeight - HEADER_H))));
            ctx.enableScissor(ix, iy + HEADER_H, ix + W, iy + visibleHeight);
            int bY = iy + HEADER_H;
            for (ModuleButton btn : buttons) {
                btn.setX(ix);
                btn.setY(bY);
                if (bY + btn.getHeight() - scrollOffset > iy + HEADER_H
                    && bY - scrollOffset < iy + visibleHeight) {
                    btn.render(ctx, mx, my, delta, scrollOffset);
                }
                bY += btn.getHeight();
            }
            ctx.disableScissor();
        }
    }

    private int totalModuleHeight() { return buttons.stream().mapToInt(ModuleButton::getHeight).sum(); }

    private static void fillRounded(DrawContext ctx, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.min(radius, Math.min(width / 2, height / 2));
        ctx.fill(x + r, y, x + width - r, y + height, color);
        for (int i = 0; i < r; i++) {
            int lineWidth = width - 2 * (r - i);
            int lineX = x + (width - lineWidth) / 2;
            ctx.fill(lineX, y + i, lineX + lineWidth, y + i + 1, color);
            ctx.fill(lineX, y + height - i - 1, lineX + lineWidth, y + height - i, color);
        }
    }

    public boolean mouseClicked(double mx, double my, int btn) {
        int ix = x, iy = y;
        if (mx >= ix && mx <= ix + W && my >= iy && my <= iy + HEADER_H) {
            if (btn == 1) { collapsed = !collapsed; return true; }
            dragging = true; dragOffX = (float)(mx - x); dragOffY = (float)(my - y);
            return true;
        }
        if (collapsed || mx < ix || mx > ix + W || my < iy + HEADER_H || my > iy + visibleHeight) return false;
        int contentY = (int) my + scrollOffset;
        for (ModuleButton button : buttons) if (button.mouseClicked(mx, contentY, btn)) return true;
        return false;
    }

    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (dragging) { x = Math.round((float) (mx - dragOffX)); y = Math.round((float) (my - dragOffY)); return true; }
        for (ModuleButton button : buttons) if (button.mouseDragged(mx, my + scrollOffset, btn)) return true;
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        if (collapsed || mx < x || mx > x + W || my < y + HEADER_H || my > y + visibleHeight) return false;
        scrollOffset += (int) (amount * 18);
        int maxScroll = Math.max(0, totalModuleHeight() - (visibleHeight - HEADER_H));
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
        return true;
    }

    public void mouseReleased() {
        dragging = false;
        for (ModuleButton button : buttons) button.mouseReleased();
    }
}
