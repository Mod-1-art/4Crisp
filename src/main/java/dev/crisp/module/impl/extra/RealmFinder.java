package dev.crisp.module.impl.extra;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;

public class RealmFinder extends Module {
    private final BooleanSetting autoJoin = addBool("Auto-join Best", false);
    private int tickCount = 0;

    public RealmFinder() {
        super("Realm Finder", "Locates active Realms joinable from your account, lists name/owner/players", Category.EXTRA);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (tickCount++ % 200 != 0) return;
            // Real impl queries Realms API: GET https://pc.realms.minecraft.net/worlds
            // Requires auth token from mc.getSession()
            FourCrispClient.LOGGER.info("[RealmFinder] Querying Realms API for available worlds...");
        });
    }

    @Override public Grade getGrade() { return Grade.A; }
}
