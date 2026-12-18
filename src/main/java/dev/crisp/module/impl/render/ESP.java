package dev.crisp.module.impl.render;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventRender3D;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import dev.crisp.util.RenderUtil;
import dev.crisp.event.impl.EventTick;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;


/*
 * NOTE: EventRender3D currently has NO producer. The Mixin that fired it
 * (MixinGameRenderer) was removed after it crashed the game on launch — its
 * expected method descriptor for 1.21.11 is a completely restructured
 * 10-parameter signature (confirmed directly from Minecraft's own Mixin
 * error output), not something safe to guess blind. This module's
 * EventRender3D subscription is therefore currently dead code — it toggles
 * fine and won't crash, but its drawing logic never actually runs until
 * that Mixin is rebuilt against the real signature.
 */
public class ESP extends Module {
    private final BooleanSetting players  = addBool("Players", true);
    private final BooleanSetting items    = addBool("Items", true);
    private final BooleanSetting storage  = addBool("Storage", true);
    private final BooleanSetting mobs     = addBool("Mobs", false);
    private final ModeSetting    mode     = addMode("Mode", new String[]{"Box","Outline","Corner"}, "Box");
    private final ColorSetting   playerCol= addColor("Player Color", 0xFF4C9EFF);
    private final ColorSetting   itemCol  = addColor("Item Color",   0xFFFFD700);
    private final List<PlayerEntity> cachedPlayers = new ArrayList<>();
    private final List<ItemEntity> cachedItems = new ArrayList<>();

    public ESP() { super("Full ESP", "See entities through walls — players, items, storage, mobs", Category.RENDER); }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            cachedPlayers.clear();
            cachedItems.clear();
            if (mc.world == null || mc.player == null) return;
            for (Entity entity : mc.world.getEntities()) {
                if (players.isEnabled() && entity instanceof PlayerEntity player && player != mc.player) {
                    cachedPlayers.add(player);
                } else if (items.isEnabled() && entity instanceof ItemEntity item) {
                    cachedItems.add(item);
                }
            }
        });
        bus.subscribe(EventRender3D.class, e -> {
            if (players.isEnabled()) for (PlayerEntity player : cachedPlayers) {
                RenderUtil.drawEntityBox(e.getMatrixStack(), player, playerCol.getValue(), e.getTickDelta());
            }
            if (items.isEnabled()) for (ItemEntity item : cachedItems) {
                RenderUtil.drawEntityBox(e.getMatrixStack(), item, itemCol.getValue(), e.getTickDelta());
            }
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
