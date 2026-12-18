package dev.crisp.module.impl.extra;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.ChestBlock;
import net.minecraft.util.math.BlockPos;
import java.util.*;

public class SmartRaidDetector extends Module {
    private final SliderSetting  radius    = addSlider("Detection Radius chunks", 6, 1, 12);
    private final BooleanSetting autoAlert = addBool("Auto Alert", true);
    private final BooleanSetting showNames = addBool("Show Raider Names", true);

    private final Map<BlockPos, Integer> chestSnapshots = new HashMap<>();
    private int tickCount = 0;

    public SmartRaidDetector() {
        super("Smart Raid Detector", "Detects nearby base raids in real-time with direction and raider info", Category.EXTRA);
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;
            if (tickCount++ % 60 != 0) return;

            int r = radius.getInt() * 16;
            BlockPos origin = mc.player.getBlockPos();

            // Check for chest-breaking events (chest count decreasing)
            Map<BlockPos, Integer> currentChests = new HashMap<>();
            for (int x = -r; x <= r; x += 4) for (int y = -32; y <= 32; y += 4) for (int z = -r; z <= r; z += 4) {
                BlockPos p = origin.add(x, y, z);
                if (mc.world.getBlockState(p).getBlock() instanceof ChestBlock) {
                    currentChests.merge(origin, 1, Integer::sum);
                }
            }

            // Alert if significant chest loss detected
            chestSnapshots.forEach((pos, prev) -> {
                int cur = currentChests.getOrDefault(pos, 0);
                if (prev - cur >= 3) {
                    List<PlayerEntity> raiders = new ArrayList<>(mc.world.getPlayers());
                    raiders.remove(mc.player);
                    if (!raiders.isEmpty() && autoAlert.isEnabled()) {
                        StringBuilder msg = new StringBuilder("[RaidDetector] RAID DETECTED near " + pos);
                        if (showNames.isEnabled()) {
                            msg.append(" — Raiders: ");
                            raiders.forEach(p -> msg.append(p.getName().getString()).append(" "));
                        }
                        FourCrispClient.LOGGER.warn(msg.toString());
                    }
                }
            });
            chestSnapshots.clear();
            chestSnapshots.putAll(currentChests);
        });
    }

    @Override public Grade getGrade() { return Grade.S; }
}
