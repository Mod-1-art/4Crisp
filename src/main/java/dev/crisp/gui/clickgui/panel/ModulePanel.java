package dev.crisp.gui.clickgui.panel;

import dev.crisp.gui.clickgui.component.ModuleButton;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class ModulePanel {
    private final Category category;
    private final List<ModuleButton> buttons = new ArrayList<>();
    private int x;
    private final int y;
    private int scrollOffset;
    private int visibleHeight;
    private boolean collapsed;

    public static final int WIDTH = 150;
    public static final int HEADER_HEIGHT = 20;
    private static final int BUTTON_STEP = 22;
    private static final int PANEL_BACKGROUND = 0xE0101014;
    private static final int HEADER_BACKGROUND = 0xE81A1A20;
    private static final int ACCENT = 0xFFFFFFFF;
    private static final int SUBTEXT = 0xFF707078;

    public ModulePanel(Category category, List<Module> modules, int x, int y) {
        this.category = category;
        this.x = x;
        this.y = y;
        for (Module module : modules) buttons.add(new ModuleButton(module, x, y, WIDTH));
    }

    public void setX(int x) { this.x = x; }

    public void setVisibleHeight(int height) {
        visibleHeight = Math.max(0, Math.min(340, height));
        scrollOffset = clampScroll(scrollOffset);
    }

    public int getContentHeight() {
        int height = 0;
        for (ModuleButton button : buttons) height += Math.max(BUTTON_STEP, button.getHeight() + 2);
        return Math.max(0, height - (buttons.isEmpty() ? 0 : 2));
    }

    private int clampScroll(int offset) {
        return Math.max(0, Math.min(offset, Math.max(0, getContentHeight() - visibleHeight)));
    }

    private int bodyHeight() {
        return HEADER_HEIGHT + (collapsed ? 0 : Math.min(visibleHeight, getContentHeight()));
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        var textRenderer = MinecraftClient.getInstance().textRenderer;
        if (textRenderer == null) return;

        int bodyHeight = bodyHeight();
        fillRounded(context, x, y, WIDTH, bodyHeight, 6, PANEL_BACKGROUND);
        drawHeader(context, textRenderer);

        if (collapsed || visibleHeight <= 0) return;

        int contentTop = y + HEADER_HEIGHT;
        int contentBottom = contentTop + Math.min(visibleHeight, getContentHeight());
        context.enableScissor(x, contentTop, x + WIDTH, contentBottom);
        int contentY = 0;
        for (ModuleButton button : buttons) {
            int drawnY = contentTop + contentY - scrollOffset;
            button.setX(x);
            button.setY(contentTop + contentY);
            if (drawnY >= contentTop && drawnY + ModuleButton.BUTTON_HEIGHT <= contentBottom) {
                button.render(context, mouseX, mouseY, delta, scrollOffset, contentTop, contentBottom);
            }
            contentY += Math.max(BUTTON_STEP, button.getHeight() + 2);
        }
        context.disableScissor();
    }

    private void drawHeader(DrawContext context, net.minecraft.client.font.TextRenderer textRenderer) {
        fillRoundedTop(context, x, y, WIDTH, HEADER_HEIGHT, 6, HEADER_BACKGROUND);
        String title = category.getName();
        int textX = x + (WIDTH - textRenderer.getWidth(title)) / 2;
        context.drawText(textRenderer, title, textX, y + 6, ACCENT, true);
        String indicator = collapsed ? "+" : "−";
        context.drawText(textRenderer, indicator, x + WIDTH - 13, y + 6, SUBTEXT, false);
    }

    private static void fillRounded(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.min(radius, Math.min(width / 2, height / 2));
        context.fill(x + r, y, x + width - r, y + height, color);
        context.fill(x, y + r, x + width, y + height - r, color);
        for (int i = 0; i < r; i++) {
            int lineWidth = width - 2 * (r - i);
            int lineX = x + (width - lineWidth) / 2;
            context.fill(lineX, y + i, lineX + lineWidth, y + i + 1, color);
            context.fill(lineX, y + height - i - 1, lineX + lineWidth, y + height - i, color);
        }
    }

    private static void fillRoundedTop(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.min(radius, Math.min(width / 2, height));
        context.fill(x, y + r, x + width, y + height, color);
        for (int i = 0; i < r; i++) {
            int lineWidth = width - 2 * (r - i);
            int lineX = x + (width - lineWidth) / 2;
            context.fill(lineX, y + i, lineX + lineWidth, y + i + 1, color);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX < x || mouseX > x + WIDTH) return false;
        if (mouseY >= y && mouseY < y + HEADER_HEIGHT) {
            if (button == 1) collapsed = !collapsed;
            return true;
        }
        int contentTop = y + HEADER_HEIGHT;
        int contentBottom = contentTop + Math.min(visibleHeight, getContentHeight());
        if (collapsed || mouseY < contentTop || mouseY >= contentBottom) return false;

        int localY = (int) mouseY - contentTop + scrollOffset;
        int contentY = 0;
        for (ModuleButton moduleButton : buttons) {
            int buttonHeight = moduleButton.getHeight();
            int step = Math.max(BUTTON_STEP, buttonHeight + 2);
            int drawnY = contentTop + contentY - scrollOffset;
            boolean fullyVisible = drawnY >= contentTop
                && drawnY + ModuleButton.BUTTON_HEIGHT <= contentBottom;
            if (fullyVisible && localY >= contentY && localY < contentY + buttonHeight) {
                moduleButton.setX(x);
                moduleButton.setY(contentTop + contentY);
                return moduleButton.mouseClicked(mouseX, mouseY + scrollOffset, button, contentTop, contentBottom, scrollOffset);
            }
            contentY += step;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (collapsed) return false;
        int contentTop = y + HEADER_HEIGHT;
        int localY = (int) mouseY - contentTop + scrollOffset;
        int contentY = 0;
        for (ModuleButton moduleButton : buttons) {
            if (localY >= contentY && localY < contentY + moduleButton.getHeight()) {
                moduleButton.setX(x);
                moduleButton.setY(contentTop + contentY);
                return moduleButton.mouseDragged(mouseX, mouseY + scrollOffset, button);
            }
            contentY += Math.max(BUTTON_STEP, moduleButton.getHeight() + 2);
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int contentTop = y + HEADER_HEIGHT;
        int contentBottom = contentTop + Math.min(visibleHeight, getContentHeight());
        if (collapsed || mouseX < x || mouseX > x + WIDTH
            || mouseY < contentTop || mouseY >= contentBottom) return false;
        scrollOffset = clampScroll(scrollOffset + (int) (amount * 18));
        return true;
    }

    public void mouseReleased() {
        for (ModuleButton button : buttons) button.mouseReleased();
    }
}
