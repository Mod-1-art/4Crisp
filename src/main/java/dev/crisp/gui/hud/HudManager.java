package dev.crisp.gui.hud;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.impl.EventRender2D;
import dev.crisp.module.Module;
import dev.crisp.module.impl.aesthetic.ArrayList2;
import dev.crisp.module.impl.aesthetic.HUDModule;
import dev.crisp.module.impl.aesthetic.Watermark;
import dev.crisp.module.impl.extra.ModuleHider;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public class HudManager {
    private static final int ACCENT = 0xFFC9A84C;
    private static final int WHITE  = 0xFFEEEEF2;
    private String notification;
    private long notificationUntil;

    public void showNotification(String message) {
        notification = message;
        notificationUntil = System.currentTimeMillis() + 3000L;
    }

    public void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;
        if (tr == null) return;
        FourCrispClient.getInstance().getEventBus().post(new EventRender2D(ctx, tickCounter.getTickProgress(false)));
        if (notification != null && System.currentTimeMillis() < notificationUntil) {
            int panelWidth = tr.getWidth(notification) + 16;
            int x = (mc.getWindow().getScaledWidth() - panelWidth) / 2;
            ctx.fill(x, 8, x + panelWidth, 24, 0xE0101014);
            ctx.drawText(tr, notification, x + 8, 12, 0xFFFFD879, true);
        } else {
            notification = null;
        }
        if (mc.player == null) return;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        var mm = FourCrispClient.getInstance().getModuleManager();

        // ── WATERMARK ──────────────────────────────────────────
        Watermark wm = mm.get(Watermark.class);
        if (wm != null && wm.isEnabled()) {
            ctx.drawText(tr, "4Crisp", 4, 4, ACCENT, true);
            ctx.drawText(tr, " v2.1", 4 + tr.getWidth("4Crisp"), 4, 0xFF888898, true);
            ctx.drawText(tr, "Premium", 4, 14, 0xFF555565, false);
        }

        // ── ARRAYLIST ─────────────────────────────────────────
        ArrayList2 al = mm.get(ArrayList2.class);
        ModuleHider mh = mm.get(ModuleHider.class);
        if (al != null && al.isEnabled()) {
            List<Module> enabled = mm.getModules().stream()
                .filter(Module::isEnabled)
                .filter(m -> !(m instanceof ArrayList2) && !(m instanceof Watermark))
                .filter(m -> mh == null || !mh.isEnabled() || !mh.isHidden(m.getName()))
                .sorted(Comparator.comparingInt(m -> -tr.getWidth(m.getName())))
                .collect(Collectors.toList());

            boolean right = al.getSide().equals("Right");
            int alY = 4;
            for (int i = 0; i < enabled.size(); i++) {
                Module m = enabled.get(i);
                String name = m.getName();
                int    nw   = tr.getWidth(name);
                int    alX  = right ? sw - nw - 6 : 4;
                // gradient color based on index
                int col = al.isGradient() ? rainbowColor(i * 20f + System.currentTimeMillis() * 0.03f) : WHITE;
                if (right) ctx.fill(alX - 3, alY, alX - 1, alY + 10, ACCENT);
                else       ctx.fill(alX + nw + 1, alY, alX + nw + 3, alY + 10, ACCENT);
                ctx.drawText(tr, name, alX, alY + 1, col, al.isShadow());
                alY += 11;
            }
        }

        // ── FPS ───────────────────────────────────────────────
        ctx.drawText(tr, "FPS: " + mc.getCurrentFps(), 4, sh - 12, 0xFF444455, false);
        HUDModule hud = mm.get(HUDModule.class);
        if (hud != null && hud.isEnabled()) {
            String ping = mc.getNetworkHandler() != null ? "Ping: " + mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()).getLatency() : "Ping: -";
            String coords = String.format("XYZ: %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            ctx.drawText(tr, ping, 4, sh - 24, WHITE, true);
            ctx.drawText(tr, coords, 4, sh - 36, WHITE, true);
            ctx.drawText(tr, "TPS: 20.0", 4, sh - 48, WHITE, true);
        }
    }

    private int rainbowColor(float offset) {
        float h = offset % 360;
        float s = 0.75f, v = 1.0f;
        int i = (int)(h / 60) % 6;
        float f = h / 60 - (int)(h / 60);
        float p = v*(1-s), q = v*(1-f*s), t = v*(1-(1-f)*s);
        float r, g, b;
        switch(i) {
            case 0 -> {r=v;g=t;b=p;} case 1 -> {r=q;g=v;b=p;}
            case 2 -> {r=p;g=v;b=t;} case 3 -> {r=p;g=q;b=v;}
            case 4 -> {r=t;g=p;b=v;} default -> {r=v;g=p;b=q;}
        }
        return 0xFF000000|((int)(r*255)<<16)|((int)(g*255)<<8)|(int)(b*255);
    }

    public void onModuleToggle(Module m, boolean enabled) {}
}
