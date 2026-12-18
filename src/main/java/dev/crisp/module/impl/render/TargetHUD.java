package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventRender2D;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.EntityUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.gui.DrawContext;

public class TargetHUD extends Module {
    private final BooleanSetting totems = addBool("Show Totems", true);
    private final BooleanSetting armor  = addBool("Show Armor",  true);
    private final BooleanSetting ping   = addBool("Show Ping",   true);
    private PlayerEntity currentTarget;

    public TargetHUD() { super("Target HUD", "Shows detailed info panel about current target", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> currentTarget = EntityUtil.getNearestPlayer(10.0));
        bus.subscribe(EventRender2D.class, e -> {
            if (currentTarget == null) return;
            DrawContext ctx = e.getContext();
            int x = 10, y = mc.getWindow().getScaledHeight() - 70;
            int w = 160, h = 60;
            int ACCENT = 0xFFC9A84C;
            ctx.fill(x, y, x+w, y+h, 0xCC0D0D0F);
            ctx.drawStrokedRectangle(x, y, w, h, ACCENT);
            ctx.drawText(mc.textRenderer, currentTarget.getName().getString(), x+5, y+5, ACCENT, true);
            float hp = currentTarget.getHealth();
            float maxHp = currentTarget.getMaxHealth();
            int barW = (int)((hp/maxHp) * (w-10));
            int barCol = hp > maxHp*0.5f ? 0xFF3DBA6E : hp > maxHp*0.25f ? 0xFFE8A44A : 0xFFE84A5F;
            ctx.fill(x+5, y+16, x+5+barW, y+22, barCol);
            ctx.fill(x+5, y+22, x+w-5, y+23, 0xFF333344);
            ctx.drawText(mc.textRenderer, String.format("HP: %.1f / %.1f", hp, maxHp), x+5, y+26, 0xFFCCCCDD, false);
            ctx.drawText(mc.textRenderer, String.format("Dist: %.1fm", mc.player != null ? mc.player.distanceTo(currentTarget) : 0), x+5, y+36, 0xFF888898, false);
            if (ping.isEnabled() && mc.getNetworkHandler() != null) {
                var entry = mc.getNetworkHandler().getPlayerListEntry(currentTarget.getUuid());
                if (entry != null) ctx.drawText(mc.textRenderer, "Ping: " + entry.getLatency() + "ms", x+90, y+36, 0xFF888898, false);
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
