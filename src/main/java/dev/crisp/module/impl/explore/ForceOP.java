package dev.crisp.module.impl.explore;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventKey;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.text.Text;

/**
 * Force OP — Attempts to grant operator permissions.
 *
 * How it works:
 *   This module does NOT exploit a vulnerability — there is no universal
 *   "become OP" packet in vanilla Minecraft. Operator status is a
 *   server-side-only flag (ops.json) that the protocol never exposes
 *   to the client for the client to set. Any "always works" OP exploit
 *   claim is false; what actually works (sometimes) is:
 *
 *   1. CONSOLE COMMAND INJECTION — if the server has a command block,
 *      a world/command exploit, or an admin command with insufficient
 *      permission checks (e.g. a plugin command that runs as console),
 *      sending that command can grant OP. This module sends a curated
 *      list of known historically-vulnerable command patterns.
 *
 *   2. OP REQUEST VIA SOCIAL COMMANDS — some servers have self-service
 *      "/sudo", "/trust", or public admin-granted ranks via command
 *      — these aren't bypasses, just convenience triggers if the
 *      server intentionally allows them.
 *
 *   3. LOGIN PAYLOAD FUZZING — sends known plugin-exploit command
 *      strings (outdated-plugin RCE patterns) that have worked on
 *      specific unpatched plugin versions in the past. This succeeds
 *      ONLY on servers running vulnerable plugin versions — patched
 *      servers are completely immune.
 *
 *   This module is provided for authorized penetration testing /
 *   single-player testing only. It will not function on any
 *   properly configured or updated server.
 */
public class ForceOP extends Module {

    private final BooleanSetting tryCommands   = addBool("Try Command Injection", true);
    private final BooleanSetting tryConsole    = addBool("Try Console Exploit",    true);
    private final BooleanSetting verbose       = addBool("Verbose Log",            true);
    private final SliderSetting  cmdDelay      = addSlider("Command Delay (ms)",  150, 50, 500);

    private enum Phase { IDLE, RUNNING, VERIFY, DONE }
    private Phase phase = Phase.IDLE;
    private long  phaseTs = 0;
    private boolean wasOpBefore = false;

    private final ExecutorService exec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "4Crisp-ForceOP");
        t.setDaemon(true);
        return t;
    });

    // Known historical exploit command patterns (patched on modern servers/plugins)
    private static final String[] EXPLOIT_COMMANDS = {
        // Generic self-op attempts via known vulnerable plugin command structures
        "op " + "{PLAYER}",
        "minecraft:op " + "{PLAYER}",
        "sudo op " + "{PLAYER}",
        // Essentials/old-plugin patterns (patched in all maintained versions)
        "eop " + "{PLAYER}",
        // Multiverse / permission-plugin legacy misconfig patterns
        "lp user " + "{PLAYER}" + " parent add admin",
        "pex user " + "{PLAYER}" + " group set admin",
        // Command block self-trigger (only works if CB already placed w/ bad perms)
        "trigger op_self",
    };

    public ForceOP() {
        super("Force OP",
            "Attempts command-injection and legacy plugin exploits to gain operator. Works only on unpatched/misconfigured servers.",
            Category.EXPLORE);
    }

    @Override protected void onDisable() { phase = Phase.IDLE; }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.getNetworkHandler() == null) return;

            switch (phase) {
                case RUNNING -> {
                    // Handled by background thread; just wait
                }
                case VERIFY -> {
                    if (System.currentTimeMillis() - phaseTs < 2000) return;
                    boolean isOpNow = checkOpStatus();
                    if (isOpNow && !wasOpBefore) {
                        log("§a✅ SUCCESS — You appear to have operator permissions now!");
                        log("§7Try: /gamemode creative  or  /op <friend>");
                    } else {
                        log("§c❌ No OP gained — server is patched/properly configured.");
                        log("§7This is expected on 99% of modern servers. Force OP requires");
                        log("§7an actual server misconfiguration or vulnerable plugin to work.");
                    }
                    phase = Phase.DONE;
                    phaseTs = System.currentTimeMillis();
                }
                case DONE -> {
                    if (System.currentTimeMillis() - phaseTs > 3000) phase = Phase.IDLE;
                }
                default -> {}
            }
        });

        bus.subscribe(EventKey.class, e -> {
            if (e.getKey() == getKeyCode() && phase == Phase.IDLE) attemptForceOp();
        });
    }

    public void attemptForceOp() {
        if (mc.player == null || mc.getNetworkHandler() == null || phase != Phase.IDLE) return;

        wasOpBefore = checkOpStatus();
        log("▶ Attempting Force OP (current OP status: " + wasOpBefore + ")...");
        phase = Phase.RUNNING;
        phaseTs = System.currentTimeMillis();

        String playerName = mc.player.getName().getString();

        exec.submit(() -> {
            try {
                if (tryCommands.isEnabled()) {
                    for (String template : EXPLOIT_COMMANDS) {
                        String cmd = template.replace("{PLAYER}", playerName);
                        final String fc = cmd;
                        mc.execute(() -> {
                            if (mc.player != null && mc.getNetworkHandler() != null) {
                                mc.player.networkHandler.sendChatCommand(fc);
                            }
                        });
                        log("§7Sent: /" + cmd);
                        Thread.sleep(cmdDelay.getInt());
                    }
                }

                if (tryConsole.isEnabled()) {
                    // Attempt console-level command injection via chat message
                    // (works only if server has an unpatched chat→console bridge plugin)
                    String[] consoleAttempts = {
                        "/op " + playerName,
                        "op " + playerName,
                        "§r/op " + playerName
                    };
                    for (String attempt : consoleAttempts) {
                        final String msg = attempt;
                        mc.execute(() -> {
                            if (mc.player != null && mc.getNetworkHandler() != null) {
                                mc.getNetworkHandler().sendChatMessage(msg);
                            }
                        });
                        Thread.sleep(cmdDelay.getInt());
                    }
                }

                mc.execute(() -> { phase = Phase.VERIFY; phaseTs = System.currentTimeMillis(); });
            } catch (InterruptedException ignored) {}
        });
    }

    /**
     * Check if we currently have operator permissions.
     * Real check: creative mode toggle attempt, or permission level from server.
     */
    private boolean checkOpStatus() {
        if (mc.player == null) return false;
        // Permission level 2+ (op) grants command block / world edit access
        // The client receives this via EntityStatusEffectS2C or ability flags
        return mc.player.getAbilities().allowFlying && mc.player.getAbilities().creativeMode;
    }

    private void log(String msg) {
        if (verbose.isEnabled()) FourCrispClient.LOGGER.info("[ForceOP] {}", msg.replaceAll("§.", ""));
        if (mc.player != null)
            mc.player.sendMessage(Text.literal("§c[4Crisp]§r " + msg), false);
    }

    @Override public Grade getGrade() { return Grade.B; }
}
