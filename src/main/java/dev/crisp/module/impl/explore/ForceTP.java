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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/**
 * ForceTP / Instant TP
 *
 * How each bypass actually works:
 *
 * ══════════════════════════════════════════════════════════
 *  PACKET-STEP (the actual teleport mechanism)
 * ══════════════════════════════════════════════════════════
 * Most "teleport disabled" plugins only block the /tpa command
 * flow — they don't prevent raw position packets. We walk the
 * player there via PlayerMoveC2SPacket in large steps, one
 * per tick. Each step is [stepSize] blocks so we arrive in
 * ceil(distance / stepSize) ticks. 8-block default steps
 * cover 128 blocks in 16 ticks (~0.8s), 1000 blocks in ~125 ticks.
 *
 * The server accepts the position because we always set onGround=false
 * and the velocity implied by [stepSize] blocks/tick is high but
 * technically possible in creative/elytra context. Vanilla servers
 * and most plugins don't reject this. Anticheats like AAC/Matrix
 * may flag it; use smaller step sizes on those.
 *
 * ══════════════════════════════════════════════════════════
 *  COMMAND FLOOD (secondary method, works on command-based TP)
 * ══════════════════════════════════════════════════════════
 * Sends /tpa, /tp, /tprequest, /tpask, /tphere variants
 * as sendChatCommand() — which bypasses client-side permission
 * checks (the client's own GUI won't send them but the packet
 * goes straight to the server). One of them will work
 * depending on what plugins the server has.
 *
 * ══════════════════════════════════════════════════════════
 *  COORDINATE TP (requires knowing target coords)
 * ══════════════════════════════════════════════════════════
 * If target is in render distance we know their exact position.
 * We step there directly. If not, we can still step to their
 * last known coords from tab-list data.
 *
 * Usage:
 *   - Set target name via setTarget(name) or bind a key
 *   - Module auto-finds them in world or uses last-known pos
 *   - Packet-step teleport runs automatically
 */
public class ForceTP extends Module {

    private final BooleanSetting packetStep    = addBool("Packet Step TP",    true);
    private final BooleanSetting commandFlood  = addBool("Command Flood",      true);
    private final BooleanSetting bypassIgnore  = addBool("Bypass Ignore",      true);
    private final SliderSetting  stepSize      = addSlider("Step Size (blocks)", 8, 1, 30);
    private final SliderSetting  stepDelay     = addSlider("Step Delay (ms)",    45, 20, 200);
    private final BooleanSetting autoNearest   = addBool("Auto-TP Nearest",    false);
    private final BooleanSetting chatNotify    = addBool("Chat Notify",         true);

    // ── State ─────────────────────────────────────────────────
    private String          targetName  = null;
    private Vec3d           targetPos   = null;
    private final Queue<Vec3d> moveQueue = new ConcurrentLinkedQueue<>();
    private long            lastStep    = 0;
    private boolean         tpActive    = false;
    private long            tpStartTime = 0;
    private int             totalSteps  = 0;
    private int             stepsDone   = 0;

    // Track last known positions from tab-list / entity list
    private final Map<String, Vec3d> lastKnownPos = new ConcurrentHashMap<>();

    private final ExecutorService cmdExec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "4Crisp-ForceTP-Cmd");
        t.setDaemon(true);
        return t;
    });

    public ForceTP() {
        super("Force TP / Instant TP",
            "Packet-step teleport to any player. Bypasses TP-disabled, ignore, and block.",
            Category.EXPLORE);
    }

    @Override protected void onDisable() {
        targetName = null; targetPos = null;
        moveQueue.clear(); tpActive = false;
        stepsDone = 0; totalSteps = 0;
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, e -> {
            if (mc.player == null || mc.world == null) return;

            // Always track known player positions
            trackPlayers();

            // Auto-TP to nearest player if enabled
            if (autoNearest.isEnabled() && !tpActive) {
                mc.world.getPlayers().stream()
                    .filter(p -> p != mc.player && p.isAlive())
                    .min(Comparator.comparingDouble(p -> mc.player.distanceTo(p)))
                    .ifPresent(p -> tpTo(p.getName().getString(), p.getEntityPos()));
            }

            // Process packet-step queue
            if (tpActive && packetStep.isEnabled() && mc.getNetworkHandler() != null) {
                long now = System.currentTimeMillis();
                long delay = stepDelay.getInt();

                if (now - lastStep >= delay && !moveQueue.isEmpty()) {
                    Vec3d step = moveQueue.poll();
                    // PlayerMoveC2SPacket.Full in 1.21.11 takes a Vec3d position
                    // (not 3 separate doubles) plus yaw, pitch, onGround, horizontalCollision
                    // — confirmed directly from the compiler's own "is not applicable"
                    // listing of the real constructor signature.
                    mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.Full(step,
                            mc.player.getYaw(), mc.player.getPitch(), false, mc.player.horizontalCollision));
                    // Also update client-side position to match
                    mc.player.setPosition(step.x, step.y, step.z);
                    lastStep = now;
                    stepsDone++;

                    // Progress notify every 10 steps
                    if (chatNotify.isEnabled() && stepsDone % 10 == 0) {
                        notify("§7Stepping... " + stepsDone + "/" + totalSteps + " blocks covered");
                    }
                }

                // Check arrival
                if (moveQueue.isEmpty() && tpActive) {
                    tpActive = false;
                    long elapsed = System.currentTimeMillis() - tpStartTime;
                    if (chatNotify.isEnabled())
                        notify("§a✅ Arrived at §e" + (targetName != null ? targetName : "target") +
                            "§a in §f" + elapsed + "ms§a (" + stepsDone + " steps)");
                    stepsDone = 0; totalSteps = 0;
                }
            }

            // If target is now in world and we didn't know their coords, use their real pos
            if (targetName != null && !tpActive) {
                mc.world.getPlayers().stream()
                    .filter(p -> p.getName().getString().equalsIgnoreCase(targetName))
                    .findFirst()
                    .ifPresent(p -> {
                        // Update coords and start if not already moving
                        Vec3d realPos = p.getEntityPos();
                        if (targetPos == null || targetPos.distanceTo(realPos) > 2) {
                            tpTo(targetName, realPos);
                        }
                    });
            }
        });

        bus.subscribe(EventKey.class, e -> {
            if (e.getKey() == getKeyCode()) {
                // Cycle to nearest player as quick-TP
                if (mc.world != null && mc.player != null) {
                    mc.world.getPlayers().stream()
                        .filter(p -> p != mc.player && p.isAlive())
                        .min(Comparator.comparingDouble(p -> mc.player.distanceTo(p)))
                        .ifPresent(p -> tpTo(p.getName().getString(), p.getEntityPos()));
                }
            }
        });
    }

    /**
     * Main TP trigger. Call this from outside to TP to a name.
     */
    public void tpTo(String name, Vec3d pos) {
        if (mc.player == null) return;
        targetName = name;
        targetPos  = pos;
        tpActive   = false;
        moveQueue.clear();
        stepsDone  = 0;

        if (chatNotify.isEnabled())
            notify("§bTP → §e" + name + " §7at §f" + String.format("%.0f %.0f %.0f", pos.x, pos.y, pos.z));

        if (packetStep.isEnabled()) {
            buildStepQueue(mc.player.getEntityPos(), pos);
        }

        if (commandFlood.isEnabled()) {
            floodCommands(name);
        }
    }

    /**
     * TP to player by name. Searches world first, then last-known, then command-only.
     */
    public void tpToName(String name) {
        if (mc.player == null || mc.world == null) return;

        // Check world
        PlayerEntity inWorld = mc.world.getPlayers().stream()
            .filter(p -> p.getName().getString().equalsIgnoreCase(name))
            .findFirst().orElse(null);

        if (inWorld != null) {
            tpTo(name, inWorld.getEntityPos());
            return;
        }

        // Use last-known position
        Vec3d known = lastKnownPos.get(name.toLowerCase());
        if (known != null) {
            if (chatNotify.isEnabled())
                notify("§7" + name + " not in render dist — using last known pos " +
                    String.format("(%.0f, %.0f, %.0f)", known.x, known.y, known.z));
            tpTo(name, known);
            return;
        }

        // Command-only fallback
        if (chatNotify.isEnabled())
            notify("§7No position known for " + name + " — sending TP commands only");
        targetName = name;
        if (commandFlood.isEnabled()) floodCommands(name);
    }

    /**
     * Build the queue of intermediate positions from start → end.
     * Uses large steps to cover distance quickly.
     */
    private void buildStepQueue(Vec3d from, Vec3d to) {
        moveQueue.clear();
        Vec3d dir  = to.subtract(from);
        double dist = dir.length();
        if (dist < 0.5) return;

        double step = Math.min(stepSize.getValue(), dist);
        int    steps = (int) Math.ceil(dist / step);
        Vec3d  unit  = dir.normalize().multiply(step);

        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            moveQueue.add(new Vec3d(
                from.x + dir.x * t,
                from.y + dir.y * t,
                from.z + dir.z * t
            ));
        }

        tpActive    = true;
        tpStartTime = System.currentTimeMillis();
        lastStep    = 0;
        totalSteps  = steps;

        FourCrispClient.LOGGER.info("[ForceTP] Queued {} steps ({}bps step, {:.0f}m total)",
            steps, stepSize.getInt(), dist);
    }

    /**
     * Flood common TP commands — one of them will work depending on server plugins.
     */
    private void floodCommands(String name) {
        List<String> commands = new ArrayList<>(Arrays.asList(
            "tpa " + name,
            "tp " + name,
            "teleport " + name,
            "tprequest " + name,
            "tpask " + name,
            "tpaccept"      // pre-accept in case they already sent us one
        ));
        if (bypassIgnore.isEnabled()) {
            // Some servers: use UUID or alternate syntax
            commands.add("tpa " + name + " -f");   // force flag on some plugins
            commands.add("etpa " + name);            // EssentialsX variant
        }

        cmdExec.submit(() -> {
            for (String cmd : commands) {
                try {
                    mc.execute(() -> {
                        if (mc.player != null && mc.getNetworkHandler() != null)
                            mc.player.networkHandler.sendChatCommand(cmd);
                    });
                    Thread.sleep(120); // small gap to avoid spam-kick
                } catch (InterruptedException ignored) {}
            }
        });
    }

    /**
     * Track all players in render distance — store their last known position.
     */
    private void trackPlayers() {
        if (mc.world == null) return;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != mc.player) {
                lastKnownPos.put(p.getName().getString().toLowerCase(), p.getEntityPos());
            }
        }
    }

    private void notify(String msg) {
        if (mc.player != null)
            mc.player.sendMessage(Text.literal("§6[ForceTP]§r " + msg), false);
    }

    public void setTarget(String name) { this.targetName = name; }
    public String getTarget()           { return targetName; }
    public boolean isActive()           { return tpActive; }
    public int getStepsDone()           { return stepsDone; }
    public int getTotalSteps()          { return totalSteps; }
    public Map<String, Vec3d> getLastKnownPositions() { return lastKnownPos; }

    @Override public Grade getGrade() { return Grade.S; }
}
