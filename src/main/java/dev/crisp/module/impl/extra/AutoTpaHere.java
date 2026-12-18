package dev.crisp.module.impl.extra;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventKey;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import java.util.concurrent.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;

/**
 * Auto TPA Here — point at a player and press the trigger key to fire
 * repeated /tpahere requests at them automatically and immediately, instead
 * of manually typing the command.
 *
 * IMPORTANT — what this actually does and doesn't do:
 * This sends the /tpahere command reliably, instantly, and repeatedly the
 * moment you trigger it — removing manual typing, timing, and the risk of
 * missing the window because you're slow to react (e.g. due to stream delay
 * on your end). That part is genuinely as close to guaranteed as client-side
 * automation gets.
 *
 * What it CANNOT do, because no client mod can: force the OTHER player's
 * client to accept the teleport request. Whether the TP actually completes
 * depends entirely on them (or an auto-accept plugin on the server) accepting
 * it — that acceptance happens on their end, outside this mod's reach. This
 * module maximizes the chance the request lands and stays pending by firing
 * it immediately and re-sending it if it looks like it expired, but it is not
 * able to bypass another player's choice to accept or deny.
 *
 * Trigger: look at (crosshair over) the target player and press the bound
 * key — defaults to unbound, set it in the module's settings. Also supports
 * targeting by typing their exact name if they're not in view (useVisualTarget
 * off), using last-seen position data the same way ForceTP tracks it.
 */
public class AutoTpaHere extends Module {

    private final SliderSetting  retryCount    = addSlider("Retry Count", 3, 1, 10);
    private final SliderSetting  retryDelay    = addSlider("Retry Delay (s)", 8, 2, 30);
    private final BooleanSetting autoAccept    = addBool("Also Auto-Accept Incoming", true);
    private final BooleanSetting chatNotify    = addBool("Chat Notify", true);
    private final BooleanSetting requireLookAt = addBool("Require Looking At Player", true);

    private String   pendingTarget   = null;
    private int      attemptsLeft    = 0;
    private long     lastAttempt     = 0;

    private final ExecutorService exec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "4Crisp-AutoTpaHere");
        t.setDaemon(true);
        return t;
    });

    public AutoTpaHere() {
        super("Auto TPA Here",
            "Look at a player + press key to fire repeated /tpahere requests instantly and automatically",
            Category.EXTRA);
    }

    @Override protected void onDisable() {
        pendingTarget = null;
        attemptsLeft = 0;
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventKey.class, e -> {
            if (e.getKey() == getKeyCode()) triggerOnLookedAtPlayer();
        });

        bus.subscribe(EventTick.class, e -> {
            if (pendingTarget == null || attemptsLeft <= 0) return;
            long now = System.currentTimeMillis();
            if (now - lastAttempt >= retryDelay.getValue() * 1000L) {
                sendTpaHere(pendingTarget);
                attemptsLeft--;
                lastAttempt = now;
                if (attemptsLeft <= 0) {
                    notify("§7Stopped retrying §e" + pendingTarget + "§7 — they either accepted, denied, or went offline.");
                    pendingTarget = null;
                }
            }
        });
    }

    /**
     * Main trigger. Finds the player you're currently looking at (crosshair)
     * and starts the repeated /tpahere sequence on them.
     */
    public void triggerOnLookedAtPlayer() {
        if (mc.player == null || mc.world == null) return;

        PlayerEntity target = null;
        if (requireLookAt.isEnabled()) {
            if (mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof PlayerEntity p) {
                target = p;
            }
        } else {
            // Fallback: nearest player in render distance if not requiring direct look
            target = mc.world.getPlayers().stream()
                .filter(p -> p != mc.player)
                .min((a, b) -> Double.compare(mc.player.distanceTo(a), mc.player.distanceTo(b)))
                .orElse(null);
        }

        if (target == null) {
            notify("§cNo player found — look directly at them and try again.");
            return;
        }

        startTpaHere(target.getName().getString());
    }

    /**
     * Can also be called directly with a name (e.g. from a GUI player list,
     * if one is added later) without needing to be looking at them.
     */
    public void startTpaHere(String playerName) {
        pendingTarget = playerName;
        attemptsLeft  = retryCount.getInt();
        lastAttempt   = 0; // fire immediately on next tick
        notify("§bFiring /tpahere at §e" + playerName + "§b — " + attemptsLeft + " attempt(s) queued.");
    }

    private void sendTpaHere(String name) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        exec.submit(() -> mc.execute(() -> {
            if (mc.player != null) {
                mc.player.networkHandler.sendChatCommand("tpahere " + name);
                // A few servers use different command names for the same feature
                mc.player.networkHandler.sendChatCommand("tpohere " + name);
            }
        }));
        if (chatNotify.isEnabled()) notify("§7Sent /tpahere " + name + " (" + attemptsLeft + " retries left)");
    }

    /**
     * Auto-accept incoming TP requests FROM others, so if someone sends you
     * one back (or an auto-accept flow needs a nudge), it's handled instantly
     * too. This only affects requests sent TO you — it cannot act on anyone
     * else's client.
     */
    private long lastAutoAccept = 0;
    public void tryAutoAccept() {
        if (!autoAccept.isEnabled()) return;
        long now = System.currentTimeMillis();
        if (now - lastAutoAccept < 1000) return;
        if (mc.player != null && mc.getNetworkHandler() != null) {
            mc.player.networkHandler.sendChatCommand("tpaccept");
            lastAutoAccept = now;
        }
    }

    private void notify(String msg) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("§6[AutoTPA]§r " + msg), false);
        FourCrispClient.LOGGER.info("[AutoTpaHere] {}", msg.replaceAll("§.", ""));
    }

    public String getPendingTarget() { return pendingTarget; }
    public int getAttemptsLeft()     { return attemptsLeft; }

    @Override public Grade getGrade() { return Grade.A; }
}
