package dev.crisp.gui.clickgui.component;

import dev.crisp.module.Module;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.ColorSetting;
import dev.crisp.module.setting.ModeSetting;
import dev.crisp.module.setting.Setting;
import dev.crisp.module.setting.SliderSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public class ModuleButton {
    private final Module module;
    private int x, y, w;
    private float hoverAnim;
    private float toggleAnim;
    private boolean expanded;

    public static final int BUTTON_HEIGHT = 20;
    private static final int SETTING_H = 16;
    private static final int CARD = 0xE81A1A20;
    private static final int CARD_HOVER = 0xE826262E;
    private static final int TEXT = 0xFFEFEFF4;
    private static final int SUBTEXT = 0xFF707078;
    private static final int ACCENT = 0xFFFFFFFF;
    private static final int[] COLOR_SWATCHES = {0xFFFFFFFF, 0xFFFF6B6B, 0xFF55D6BE, 0xFF6BA8FF, 0xFFFFD166};

    public ModuleButton(Module module, int x, int y, int w) {
        this.module = module; this.x = x; this.y = y; this.w = w;
    }

    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
    public int getHeight() { return BUTTON_HEIGHT + (expanded ? module.getSettings().size() * SETTING_H : 0); }

    public void render(DrawContext ctx, int mx, int my, float delta, int scrollOffset, int contentTop, int contentBottom) {
        TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
        if (textRenderer == null) return;
        int drawY = y - scrollOffset;
        int height = getHeight();
        boolean hovered = mx >= x && mx <= x + w && my >= drawY && my <= drawY + BUTTON_HEIGHT;
        boolean enabled = module.isEnabled();
        hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.15f;
        toggleAnim = Math.max(0.0f, Math.min(1.0f, toggleAnim + (enabled ? 0.2f : -0.2f)));

        fillRounded(ctx, x, drawY, w, height, 3, blend(CARD, CARD_HOVER, hoverAnim));
        ctx.fill(x + 6, drawY + BUTTON_HEIGHT - 1, x + w - 6, drawY + BUTTON_HEIGHT, 0x44707078);

        ctx.drawText(textRenderer, fit(textRenderer, module.getName(), w - 48), x + 7, drawY + 6, TEXT, enabled);

        int toggleX = x + w - 34;
        int toggleY = drawY + 4;
        fillRounded(ctx, toggleX, toggleY, 27, 12, 6, enabled ? 0xFFFFFFFF : 0xFF505058);
        int leftX = toggleX + 2;
        int rightX = toggleX + 17;
        int knobX = Math.round(leftX + (rightX - leftX) * toggleAnim);
        fillCircle(ctx, knobX + 4, toggleY + 6, 4, enabled ? 0xFF17171C : 0xFFEFEFF4);

        if (expanded) {
            int rowY = drawY + BUTTON_HEIGHT;
            for (Setting<?> setting : module.getSettings()) {
                if (rowY >= contentTop && rowY + SETTING_H <= contentBottom) {
                    drawSetting(ctx, textRenderer, setting, rowY);
                }
                rowY += SETTING_H;
            }
        }
    }

    public boolean mouseClicked(double mx, double my, int btn, int contentTop, int contentBottom, int scrollOffset) {
        if (mx < x || mx > x + w) return false;
        int drawY = y - scrollOffset;
        if (my >= y && my < y + BUTTON_HEIGHT) {
            int toggleX = x + w - 34;
            if (btn == 0 && mx >= toggleX) {
                module.toggle();
            } else if (btn == 0) {
                expanded = !expanded;
            }
            return true;
        }
        if (!expanded || (btn != 0 && btn != 1) || my < y + BUTTON_HEIGHT || my >= y + getHeight()) return false;
        int rowDrawY = drawY + BUTTON_HEIGHT + ((int) my - y - BUTTON_HEIGHT);
        if (rowDrawY < contentTop || rowDrawY + SETTING_H > contentBottom) return false;
        int index = (int) (my - y - BUTTON_HEIGHT) / SETTING_H;
        if (index < 0 || index >= module.getSettings().size()) return false;
        Setting<?> setting = module.getSettings().get(index);
        if (setting instanceof BooleanSetting booleanSetting) booleanSetting.toggle();
        else if (setting instanceof ModeSetting modeSetting) modeSetting.cycle();
        else if (setting instanceof ColorSetting colorSetting) cycleColor(colorSetting);
        else if (setting instanceof SliderSetting sliderSetting) {
            double step = Math.max(0.1, (sliderSetting.getMax() - sliderSetting.getMin()) / 100.0);
            boolean decrease = btn == 1 || isShiftDown();
            sliderSetting.setValue(Math.max(sliderSetting.getMin(), Math.min(sliderSetting.getMax(),
                sliderSetting.getValue() + (decrease ? -step : step))));
        }
        return true;
    }

    public boolean mouseDragged(double mx, double my, int btn) { return false; }

    public void mouseReleased() {}

    private void drawSetting(DrawContext ctx, TextRenderer tr, Setting<?> setting, int rowY) {
        ctx.fill(x + 4, rowY, x + w - 4, rowY + SETTING_H, 0x66333339);
        ctx.drawText(tr, fit(tr, setting.getName(), 68), x + 7, rowY + 4, SUBTEXT, false);
        if (setting instanceof BooleanSetting booleanSetting) {
            String value = booleanSetting.isEnabled() ? "ON" : "OFF";
            ctx.drawText(tr, value, x + w - tr.getWidth(value) - 8, rowY + 4,
                booleanSetting.isEnabled() ? ACCENT : SUBTEXT, false);
        } else if (setting instanceof ModeSetting modeSetting) {
            String value = fit(tr, modeSetting.getValue(), 55);
            ctx.drawText(tr, value, x + w - tr.getWidth(value) - 8, rowY + 4, TEXT, false);
        } else if (setting instanceof SliderSetting sliderSetting) {
            String value = fit(tr, format(sliderSetting.getValue()), 34);
            ctx.drawText(tr, value, x + w - tr.getWidth(value) - 8, rowY + 2, TEXT, false);
            int sliderLeft = x + w - 49;
            int sliderRight = x + w - 8;
            int trackY = rowY + 12;
            ctx.fill(sliderLeft, trackY, sliderRight, trackY + 2, 0xFF505058);
            double ratio = (sliderSetting.getValue() - sliderSetting.getMin()) /
                Math.max(0.0001, sliderSetting.getMax() - sliderSetting.getMin());
            ctx.fill(sliderLeft, trackY, sliderLeft + (int) ((sliderRight - sliderLeft) * ratio), trackY + 2, ACCENT);
        } else if (setting instanceof ColorSetting colorSetting) {
            fillRounded(ctx, x + w - 24, rowY + 3, 16, 10, 3, colorSetting.getValue());
        }
    }

    private static void cycleColor(ColorSetting setting) {
        int next = 0;
        for (int i = 0; i < COLOR_SWATCHES.length; i++) {
            if (COLOR_SWATCHES[i] == setting.getValue()) { next = (i + 1) % COLOR_SWATCHES.length; break; }
        }
        setting.setValue(COLOR_SWATCHES[next]);
    }

    private static String format(double value) {
        return String.format("%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static String fit(TextRenderer renderer, String text, int maxWidth) {
        if (renderer.getWidth(text) <= maxWidth) return text;
        String suffix = "...";
        String fitted = text;
        while (!fitted.isEmpty() && renderer.getWidth(fitted + suffix) > maxWidth) {
            fitted = fitted.substring(0, fitted.length() - 1);
        }
        return fitted + suffix;
    }

    private static int blend(int first, int second, float amount) {
        int a = (int) (((first >>> 24) & 255) + ((((second >>> 24) & 255) - ((first >>> 24) & 255)) * amount));
        int r = (int) (((first >>> 16) & 255) + ((((second >>> 16) & 255) - ((first >>> 16) & 255)) * amount));
        int g = (int) (((first >>> 8) & 255) + ((((second >>> 8) & 255) - ((first >>> 8) & 255)) * amount));
        int b = (int) ((first & 255) + (((second & 255) - (first & 255)) * amount));
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static void fillRounded(DrawContext ctx, int x, int y, int width, int height, int radius, int color) {
        int r = Math.min(radius, Math.min(width / 2, height / 2));
        ctx.fill(x + r, y, x + width - r, y + height, color);
        ctx.fill(x, y + r, x + width, y + height - r, color);
        for (int i = 0; i < r; i++) {
            int lineWidth = width - 2 * (r - i);
            int lineX = x + (width - lineWidth) / 2;
            ctx.fill(lineX, y + i, lineX + lineWidth, y + i + 1, color);
            ctx.fill(lineX, y + height - i - 1, lineX + lineWidth, y + height - i, color);
        }
    }

    private static boolean isShiftDown() {
        long handle = MinecraftClient.getInstance().getWindow().getHandle();
        return GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
            || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private static void fillCircle(DrawContext ctx, int centerX, int centerY, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int halfWidth = (int) Math.sqrt(radius * radius - dy * dy);
            ctx.fill(centerX - halfWidth, centerY + dy, centerX + halfWidth + 1, centerY + dy + 1, color);
        }
    }
}
