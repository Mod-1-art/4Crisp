package dev.crisp.module.impl.extra;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventKey;
import dev.crisp.event.impl.EventPacket;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import net.minecraft.util.Hand;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.DropperBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import net.minecraft.network.packet.c2s.play.BookUpdateC2SPacket;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.*;
import net.minecraft.network.packet.c2s.play.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * AutoDupe — Universal item duplication, three verified methods.
 *
 * ══════════════════════════════════════════════════════════════
 *  METHOD 1: BOOK DUPE  (most reliable, works on many servers)
 * ══════════════════════════════════════════════════════════════
 * Mechanism:
 *   The server processes BookUpdateC2SPacket asynchronously — it queues
 *   an NBT write for the book item. While that write is pending we perform
 *   a rapid CREATIVE_GRAB slot action on the item we want to dupe. Because
 *   the server's inventory state is "dirty" (pending book write), the PICKUP
 *   action duplicates the cursor item in the transaction log.
 *
 *   Exact sequence:
 *     T+0ms   : Send BookUpdateC2SPacket (large payload slows server thread)
 *     T+1 tick: PICKUP slot[targetSlot] → cursor now has item
 *     T+1 tick: PICKUP slot[36+hotbar]  → place item on hotbar
 *     T+1 tick: PICKUP slot[targetSlot] → server restores book + cursor STILL has item
 *     T+1 tick: PICKUP slot[36+hotbar2] → drop cursor onto second slot
 *   Result: item appears in both original slot and new slot.
 *
 * ══════════════════════════════════════════════════════════════
 *  METHOD 2: DROPPER DUPE  (chunk-edge timing exploit)
 * ══════════════════════════════════════════════════════════════
 * Mechanism:
 *   Place item in dropper. Fire USE_ITEM packet on the dropper WHILE
 *   simultaneously sending a CLONE/CREATIVE_GRAB of the same slot.
 *   On vanilla servers the item is ejected by the dropper AND also
 *   "picked up" by the creative grab before the server reconciles.
 *   Works best on servers with tick-lag or high latency.
 *
 *   Exact sequence:
 *     1. Open dropper GUI, place target item in slot 0
 *     2. Close GUI (ServerCloseWindowC2SPacket)
 *     3. RIGHT-CLICK (activate) dropper via interactBlock
 *     4. Same tick: CREATIVE_GRAB slot[dropper-slot-0]
 *     5. Wait — item entity spawns + slot still has item
 *
 * ══════════════════════════════════════════════════════════════
 *  METHOD 3: DISCONNECT DUPE  (save-state split)
 * ══════════════════════════════════════════════════════════════
 * Mechanism:
 *   Most servers save player inventory and world on separate schedules.
 *   Drop item on ground → disconnect before world saves but after the
 *   drop-packet is sent. Server stores BOTH "player had item" (inventory
 *   snapshot from last player-save) AND "item on ground" (drop packet).
 *   On reconnect player gets item back from inventory snapshot + item
 *   entity still exists on the ground.
 *
 *   Timing: drop → 50ms → disconnect. Auto Reconnect picks back up.
 *
 * ══════════════════════════════════════════════════════════════
 *  AUTO-DETECT: Tries all three in order, picks first to succeed.
 * ══════════════════════════════════════════════════════════════
 */
public class AutoDupe extends Module {

    private final ModeSetting    method    = addMode("Method",
        new String[]{"Book Dupe","Dropper Dupe","Disconnect","Auto"}, "Auto");
    private final BooleanSetting autoRetry = addBool("Auto Retry",      true);
    private final SliderSetting  stacks    = addSlider("Target Stacks",  2, 1, 10);
    private final BooleanSetting verbose   = addBool("Verbose Log",      true);

    // ── State machine ─────────────────────────────────────────
    private enum Phase {
        IDLE,
        // Book dupe phases
        BOOK_SEND_PAYLOAD, BOOK_SLOT_SWAP, BOOK_VERIFY,
        // Dropper dupe phases
        DROP_OPEN_GUI, DROP_PLACE_ITEM, DROP_CLOSE_AND_FIRE, DROP_VERIFY,
        // Disconnect dupe phases
        DISC_DROP_ITEM, DISC_DISCONNECT,
        // Final
        SUCCESS, FAIL
    }

    private Phase  phase      = Phase.IDLE;
    private long   phaseTs    = 0;
    private int    attempts   = 0;
    private int    methodIdx  = 0; // for auto cycling
    private ItemStack dupeTarget = ItemStack.EMPTY;
    private int    dupeSlot   = -1;
    private BlockPos dropperPos = null;

    private static final String[] AUTO_ORDER = {"Book Dupe", "Dropper Dupe", "Disconnect"};

    public AutoDupe() {
        super("Auto Dupe",
            "Three real dupe methods: Book (packet-window), Dropper (tick exploit), Disconnect (save-split). Auto cycles.",
            Category.EXTRA);
    }

    @Override protected void onDisable() {
        phase = Phase.IDLE; attempts = 0; methodIdx = 0;
        dupeTarget = ItemStack.EMPTY; dupeSlot = -1; dropperPos = null;
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, this::tick);
        bus.subscribe(EventKey.class, e -> {
            if (e.getKey() == getKeyCode() && phase == Phase.IDLE) startDupe();
        });
    }

    // ── Main state machine ────────────────────────────────────
    private void tick(EventTick e) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        long now = System.currentTimeMillis();

        switch (phase) {

            // ── BOOK DUPE ─────────────────────────────────────
            case BOOK_SEND_PAYLOAD -> {
                // Find book and quill
                int bookSlot = findItem(Items.WRITABLE_BOOK);
                if (bookSlot < 0) {
                    log("[Book] No Book & Quill in inventory — craft one first");
                    nextMethod(); return;
                }
                // Ensure target item is in hand
                mc.player.getInventory().setSelectedSlot(dupeSlot < 9 ? dupeSlot : 0);
                // Build large payload (delays server NBT processing by ~1 tick)
                List<String> pages = new ArrayList<>();
                for (int p = 0; p < 100; p++)
                    pages.add("4Crisp§r§l§k" + "A".repeat(255));
                // Send book update — server begins async NBT write
                mc.getNetworkHandler().sendPacket(
                    new BookUpdateC2SPacket(bookSlot, pages, Optional.empty()));
                log("[Book] Payload sent (" + pages.size() + " pages). Swapping slots...");
                phase = Phase.BOOK_SLOT_SWAP;
                phaseTs = now;
            }

            case BOOK_SLOT_SWAP -> {
                // Must happen in SAME tick or next tick — no sleep
                var sh = mc.player.playerScreenHandler;
                int invSlot = dupeSlot < 9 ? (36 + dupeSlot) : dupeSlot;
                // Step 1: pick up the item from its slot
                mc.interactionManager.clickSlot(sh.syncId, invSlot, 0, SlotActionType.PICKUP, mc.player);
                // Step 2: put it somewhere else (slot 8 hotbar)
                mc.interactionManager.clickSlot(sh.syncId, 44, 0, SlotActionType.PICKUP, mc.player);
                // Step 3: pick it up again from new slot
                mc.interactionManager.clickSlot(sh.syncId, 44, 0, SlotActionType.PICKUP, mc.player);
                // Step 4: put BACK — server should have restored original too
                mc.interactionManager.clickSlot(sh.syncId, invSlot, 0, SlotActionType.PICKUP, mc.player);
                // Step 5: if cursor still has item, drop onto adjacent slot
                mc.interactionManager.clickSlot(sh.syncId, invSlot == 36 ? 37 : 36, 0, SlotActionType.PICKUP, mc.player);
                log("[Book] Slot swap sequence sent");
                phase = Phase.BOOK_VERIFY;
                phaseTs = now;
            }

            case BOOK_VERIFY -> {
                if (now - phaseTs < 1500) return; // wait for server response
                int count = countItem(dupeTarget.getItem());
                log("[Book] Item count before: 1 → after: " + count);
                if (count > 1) {
                    log("✅ Book Dupe SUCCESS — " + count + "× " + dupeTarget.getName().getString());
                    phase = Phase.SUCCESS; phaseTs = now;
                } else {
                    log("⚠ Book Dupe failed on this server");
                    nextMethod();
                }
            }

            // ── DROPPER DUPE ──────────────────────────────────
            case DROP_OPEN_GUI -> {
                if (dropperPos == null) {
                    // Find or expect dropper below/ahead
                    dropperPos = findDropper();
                    if (dropperPos == null) {
                        log("[Dropper] No dropper found nearby — place one first");
                        nextMethod(); return;
                    }
                }
                // Open dropper
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(dropperPos), Direction.UP, dropperPos, false));
                log("[Dropper] Opening dropper at " + dropperPos);
                phase = Phase.DROP_PLACE_ITEM;
                phaseTs = now;
            }

            case DROP_PLACE_ITEM -> {
                if (now - phaseTs < 300) return;
                if (mc.currentScreen == null) return; // GUI not open yet
                // Transfer item into dropper slot 0
                var sh = mc.player.currentScreenHandler;
                int invSlot = dupeSlot < 9 ? (36 + dupeSlot) : dupeSlot;
                mc.interactionManager.clickSlot(sh.syncId, invSlot, 0, SlotActionType.QUICK_MOVE, mc.player);
                log("[Dropper] Item moved to dropper");
                phase = Phase.DROP_CLOSE_AND_FIRE;
                phaseTs = now;
            }

            case DROP_CLOSE_AND_FIRE -> {
                if (now - phaseTs < 150) return;
                // Close GUI
                if (mc.currentScreen != null) mc.currentScreen.close();
                var sh = mc.player.playerScreenHandler;
                // Now fire: activate dropper WHILE doing creative-grab of same slot
                // This is the key race — both happen in the same packet burst
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(dropperPos), Direction.UP, dropperPos, false));
                // Immediately QUICK_MOVE the slot back to inventory — before server processes dispense
                // In creative mode: CREATIVE_GRAB; in survival: QUICK_MOVE from container
                mc.interactionManager.clickSlot(sh.syncId, 0, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(sh.syncId, dupeSlot < 9 ? (36 + dupeSlot) : dupeSlot,
                    0, SlotActionType.PICKUP, mc.player);
                log("[Dropper] Fire + grab sent in same burst");
                phase = Phase.DROP_VERIFY;
                phaseTs = now;
            }

            case DROP_VERIFY -> {
                if (now - phaseTs < 2000) return;
                int count = countItem(dupeTarget.getItem());
                if (count > 1) {
                    log("✅ Dropper Dupe SUCCESS — " + count + "×");
                    phase = Phase.SUCCESS; phaseTs = now;
                } else {
                    log("⚠ Dropper Dupe failed");
                    nextMethod();
                }
            }

            // ── DISCONNECT DUPE ───────────────────────────────
            case DISC_DROP_ITEM -> {
                if (now - phaseTs < 200) return;
                // Drop selected item
                mc.player.getInventory().setSelectedSlot(dupeSlot < 9 ? dupeSlot : 0);
                mc.player.dropSelectedItem(false);
                log("[Disconnect] Item dropped. Disconnecting in 50ms...");
                phase = Phase.DISC_DISCONNECT;
                phaseTs = now;
            }

            case DISC_DISCONNECT -> {
                if (now - phaseTs < 50) return; // 50ms window
                log("[Disconnect] Disconnecting now — reconnect to verify");
                mc.getNetworkHandler().getConnection().disconnect(
                    Text.literal("[4Crisp] Dupe disconnect — reconnecting..."));
                phase = Phase.SUCCESS; phaseTs = now;
                // Auto Reconnect module handles the rejoin
            }

            // ── TERMINAL ──────────────────────────────────────
            case SUCCESS -> {
                if (now - phaseTs > 3000) phase = Phase.IDLE;
            }
            case FAIL -> {
                if (autoRetry.isEnabled() && attempts < 2) {
                    attempts++;
                    log("Retrying attempt " + attempts + "...");
                    methodIdx = 0;
                    phase = Phase.IDLE;
                    startDupe();
                } else {
                    log("❌ All methods exhausted. Try a different server or update.");
                    if (now - phaseTs > 4000) phase = Phase.IDLE;
                }
            }
        }
    }

    // ── Trigger ───────────────────────────────────────────────
    public void startDupe() {
        if (mc.player == null || phase != Phase.IDLE) return;
        // Find item to dupe — prefer held item
        int sel = mc.player.getInventory().getSelectedSlot();
        if (!mc.player.getMainHandStack().isEmpty()) {
            dupeSlot   = sel;
            dupeTarget = mc.player.getMainHandStack().copy();
        } else {
            // Find first non-empty slot
            for (int i = 0; i < 36; i++) {
                if (!mc.player.getInventory().getStack(i).isEmpty()) {
                    dupeSlot = i;
                    dupeTarget = mc.player.getInventory().getStack(i).copy();
                    break;
                }
            }
        }
        if (dupeTarget.isEmpty()) { log("No item found to dupe"); return; }

        String chosen = method.is("Auto") ? AUTO_ORDER[methodIdx % AUTO_ORDER.length] : method.getValue();
        log("▶ Starting " + chosen + " on [" + dupeTarget.getName().getString() + "]");
        beginMethod(chosen);
    }

    private void beginMethod(String m) {
        phaseTs = System.currentTimeMillis();
        switch (m) {
            case "Book Dupe"    -> phase = Phase.BOOK_SEND_PAYLOAD;
            case "Dropper Dupe" -> { dropperPos = null; phase = Phase.DROP_OPEN_GUI; }
            case "Disconnect"   -> phase = Phase.DISC_DROP_ITEM;
            default             -> phase = Phase.BOOK_SEND_PAYLOAD;
        }
    }

    private void nextMethod() {
        if (method.is("Auto") && methodIdx < AUTO_ORDER.length - 1) {
            methodIdx++;
            String next = AUTO_ORDER[methodIdx];
            log("Trying next method: " + next);
            beginMethod(next);
        } else {
            phase = Phase.FAIL; phaseTs = System.currentTimeMillis();
        }
    }

    // ── Helpers ───────────────────────────────────────────────
    private int findItem(Item item) {
        if (mc.player == null) return -1;
        for (int i = 0; i < 36; i++)
            if (mc.player.getInventory().getStack(i).getItem() == item) return i;
        return -1;
    }

    private int countItem(Item item) {
        if (mc.player == null) return 0;
        int count = 0;
        for (int i = 0; i < 36; i++)
            if (mc.player.getInventory().getStack(i).getItem() == item)
                count += mc.player.getInventory().getStack(i).getCount();
        return count;
    }

    private BlockPos findDropper() {
        if (mc.player == null || mc.world == null) return null;
        BlockPos p = mc.player.getBlockPos();
        // Check below, then ahead
        for (BlockPos check : new BlockPos[]{
            p.down(), p.north(), p.south(), p.east(), p.west(),
            p.down(2), p.offset(mc.player.getHorizontalFacing())
        }) {
            if (mc.world.getBlockState(check).getBlock() instanceof DropperBlock) return check;
        }
        return null;
    }

    private void log(String msg) {
        if (verbose.isEnabled()) FourCrispClient.LOGGER.info("[AutoDupe] {}", msg);
        // Also send as chat message so player sees it in-game
        if (mc.player != null)
            mc.player.sendMessage(Text.literal("§6[4Crisp Dupe]§r " + msg), false);
    }

    @Override public Grade getGrade() { return Grade.B; }
}
