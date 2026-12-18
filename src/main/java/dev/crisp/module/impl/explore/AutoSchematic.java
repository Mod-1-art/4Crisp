package dev.crisp.module.impl.explore;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventRender2D;
import dev.crisp.event.impl.EventTick;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import dev.crisp.module.setting.ModeSetting;
import dev.crisp.module.setting.SliderSetting;
import dev.crisp.util.RotationUtil;
import dev.crisp.util.SchematicBlock;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class AutoSchematic extends Module {
    private static final String NONE = "(none)";
    private final String[] schematicNames = findSchematicNames();
    private final ModeSetting fileName = addMode("File Name", schematicNames, schematicNames[0]);
    private final SliderSetting reach = addSlider("Reach", 4.5, 1.0, 6.0);
    private final SliderSetting blocksPerTick = addSlider("Blocks Per Tick", 1.0, 1.0, 4.0);
    private final BooleanSetting clearObstructions = addBool("Clear Obstructions", true);
    private final BooleanSetting clearArea = addBool("Clear Area", false);
    private final SliderSetting miningDelay = addSlider("Mining Delay", 2.0, 0.0, 10.0);
    private final BooleanSetting autoWalk = addBool("Auto Walk", false);
    private final BooleanSetting afkMode = addBool("AFK Mode", false);
    private final BooleanSetting ignoreTeleport = addBool("Ignore Teleport", false);
    private final ModeSetting rotation = addMode("Rotation", new String[]{"Direct", "Smooth"}, "Smooth");
    private final BooleanSetting autoResume = addBool("Auto Resume", false);
    private final BooleanSetting autoReconnect = addBool("Auto Reconnect", false);
    private final ModeSetting buildRotation = addMode("Build Rotation", new String[]{"0", "90", "180", "270"}, "0");
    private final ModeSetting mirror = addMode("Mirror", new String[]{"None", "X", "Z"}, "None");

    private final Path schematicDirectory = FabricLoader.getInstance().getGameDir()
        .resolve("config/fourcrisp/schematics");
    private final Path progressFile = FabricLoader.getInstance().getGameDir()
        .resolve("config/fourcrisp/schematic-progress.json");
    private final List<SchematicBlock> blocks = new ArrayList<>();
    private final List<BlockPos> excavationQueue = new ArrayList<>();
    private final Map<BlockPos, BlockState> schematicStates = new HashMap<>();
    private int currentIndex;
    private int excavationIndex;
    private int miningCooldown;
    private boolean excavationComplete = true;
    private BlockPos origin;
    private String schematicName = "";
    private String schematicFileName = "";
    private boolean running;
    private boolean enabledAutoReconnect;
    private String status = "IDLE";
    private Vec3d lastValidPosition;
    private int teleportStatusTicks;

    public AutoSchematic() {
        super("Auto Schematic", "Builds a Litematica schematic from a selected origin", Category.EXPLORE);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (isEnabled() && running && client.player == null) status = "DISCONNECTED";
        });
    }

    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventTick.class, event -> tickBuild());
        bus.subscribe(EventRender2D.class, event -> renderHud(event.getContext()));
    }

    @Override protected void onEnable() {
        if (mc.player == null) return;
        if (autoResume.isEnabled() && resumeProgress()) {
            enableAutoReconnectIfNeeded();
            return;
        }
        if (!NONE.equals(fileName.getValue())) {
            loadSchematic(fileName.getValue(), mc.player.getBlockPos());
            saveProgress();
        }
        enableAutoReconnectIfNeeded();
    }

    @Override protected void onDisable() {
        running = false;
        releaseForward();
        saveProgress();
        if (enabledAutoReconnect) {
            AutoReconnect reconnect = FourCrispClient.getInstance().getModuleManager().get(AutoReconnect.class);
            if (reconnect != null) reconnect.setEnabled(false);
            enabledAutoReconnect = false;
        }
    }

    public static boolean handleChatCommand(String message) {
        if (!message.startsWith(".schem")) return false;
        if (!message.startsWith(".schem load ")) {
            FourCrispClient.LOGGER.info("Usage: .schem load <name>");
            return true;
        }
        FourCrispClient client = FourCrispClient.getInstance();
        if (client == null || client.getModuleManager() == null || client.mc().player == null) return true;
        AutoSchematic module = client.getModuleManager().get(AutoSchematic.class);
        if (module == null) return true;
        module.commandLoad(message.substring(".schem load ".length()).trim());
        return true;
    }

    public static void onServerTeleport() {
        FourCrispClient client = FourCrispClient.getInstance();
        if (client == null || client.getModuleManager() == null) return;
        AutoSchematic module = client.getModuleManager().get(AutoSchematic.class);
        if (module != null) module.handleTeleport();
    }

    private void commandLoad(String requestedName) {
        if (mc.player == null || requestedName.isBlank()) return;
        if (!isEnabled()) setEnabled(true);
        loadSchematic(requestedName, mc.player.getBlockPos());
        saveProgress();
        enableAutoReconnectIfNeeded();
    }

    private void enableAutoReconnectIfNeeded() {
        if (!autoReconnect.isEnabled() || !running || enabledAutoReconnect) return;
        AutoReconnect reconnect = FourCrispClient.getInstance().getModuleManager().get(AutoReconnect.class);
        if (reconnect != null && !reconnect.isEnabled()) {
            reconnect.setEnabled(true);
            enabledAutoReconnect = true;
        }
    }

    private void loadSchematic(String requestedName, BlockPos schematicOrigin) {
        try {
            Files.createDirectories(schematicDirectory);
            String filename = requestedName.endsWith(".litematic") ? requestedName : requestedName + ".litematic";
            Path file = schematicDirectory.resolve(filename).normalize();
            if (!file.getParent().equals(schematicDirectory.normalize()) || !Files.isRegularFile(file)) {
                status = "OBSTRUCTED";
                FourCrispClient.LOGGER.warn("[AutoSchematic] Schematic not found: {}", filename);
                return;
            }

            SchematicBuilder.SchematicData data = SchematicBuilder.load(file);
            blocks.clear();
            blocks.addAll(data.blocks());
            schematicStates.clear();
            for (SchematicBlock block : blocks) schematicStates.put(block.getLocalPos(), block.getState());
            schematicName = data.name();
            schematicFileName = filename;
            origin = schematicOrigin.toImmutable();
            currentIndex = 0;
            running = !blocks.isEmpty();
            status = running ? "PLACING" : "IDLE";
            lastValidPosition = mc.player.getEntityPos();
            buildExcavationQueue(data.minLocal(), data.maxLocal());
            sortRemainingBlocks();
            selectFile(filename);
            FourCrispClient.LOGGER.info("[AutoSchematic] Loaded {} ({} regions, {} non-air blocks)",
                schematicName, data.regionCount(), blocks.size());
        } catch (IOException | RuntimeException exception) {
            status = "OBSTRUCTED";
            FourCrispClient.LOGGER.error("[AutoSchematic] Failed to load schematic {}", requestedName, exception);
        }
    }

    private void tickBuild() {
        if (mc.player == null || mc.world == null || mc.interactionManager == null || !running || origin == null) {
            if (mc.player == null && running) status = "DISCONNECTED";
            return;
        }
        lastValidPosition = mc.player.getEntityPos();
        if (teleportStatusTicks > 0) teleportStatusTicks--;
        if (afkMode.isEnabled() && autoWalk.isEnabled()) {
            autoWalk.setValue(false);
            mc.player.sendMessage(Text.literal("AFK mode disabled Auto Walk"), true);
        }
        if (clearArea.isEnabled() && !excavationComplete) {
            if (miningCooldown > 0) {
                miningCooldown--;
                return;
            }
            while (excavationIndex < excavationQueue.size()) {
                BlockPos local = excavationQueue.get(excavationIndex);
                BlockPos target = worldPosition(local);
                BlockState current = mc.world.getBlockState(target);
                BlockState expected = schematicStates.get(local);
                if (current.isAir() || current.equals(expected)) {
                    excavationIndex++;
                    continue;
                }
                BlockState above = mc.world.getBlockState(target.up());
                if (above.isOf(Blocks.OBSIDIAN) || above.isOf(Blocks.BEDROCK)) {
                    excavationIndex++;
                    continue;
                }
                mc.interactionManager.attackBlock(target, Direction.UP);
                mc.player.swingHand(Hand.MAIN_HAND);
                miningCooldown = miningDelay.getInt();
                status = "OBSTRUCTED";
                return;
            }
            excavationComplete = true;
        }
        if (currentIndex >= blocks.size()) {
            running = false;
            status = "IDLE";
            releaseForward();
            try {
                Files.deleteIfExists(progressFile);
            } catch (IOException exception) {
                FourCrispClient.LOGGER.warn("[AutoSchematic] Could not clear completed progress", exception);
            }
            return;
        }

        int placedThisTick = 0;
        int budget = afkMode.isEnabled() ? 1 : blocksPerTick.getInt();
        while (placedThisTick < budget && currentIndex < blocks.size()) {
            SchematicBlock schematicBlock = blocks.get(currentIndex);
            BlockPos target = worldPosition(schematicBlock.getLocalPos());
            BlockState currentState = mc.world.getBlockState(target);
            if (currentState.equals(schematicBlock.getState())) {
                markPlaced(schematicBlock);
                placedThisTick++;
                continue;
            }

            double distance = mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(target));
            if (distance > 2.0 && autoWalk.isEnabled()) {
                face(target);
                mc.options.forwardKey.setPressed(true);
            } else {
                releaseForward();
            }
            if (distance > reach.getValue()) {
                status = "PLACING";
                return;
            }

            if (!currentState.isAir()) {
                schematicBlock.setObstructed(true);
                if (clearObstructions.isEnabled()) {
                    mc.interactionManager.attackBlock(target, Direction.UP);
                    mc.player.swingHand(Hand.MAIN_HAND);
                }
                status = "OBSTRUCTED";
                return;
            }

            Item requiredItem = schematicBlock.getState().getBlock().asItem();
            int hotbarSlot = findHotbarItem(requiredItem);
            if (hotbarSlot < 0) {
                schematicBlock.setObstructed(true);
                status = "OBSTRUCTED";
                return;
            }

            schematicBlock.setObstructed(false);
            mc.player.getInventory().setSelectedSlot(hotbarSlot);
            face(target);
            BlockPos adjacent = target.down();
            Vec3d hitPosition = Vec3d.ofCenter(adjacent).add(0.0, 0.5, 0.0);
            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                new BlockHitResult(hitPosition, Direction.UP, adjacent, false));
            mc.player.swingHand(Hand.MAIN_HAND);
            markPlaced(schematicBlock);
            placedThisTick++;
        }
        status = "PLACING";
    }

    private void markPlaced(SchematicBlock block) {
        block.setPlaced(true);
        block.setObstructed(false);
        currentIndex++;
        if (currentIndex % 10 == 0) saveProgress();
    }

    private void buildExcavationQueue(BlockPos minLocal, BlockPos maxLocal) {
        excavationQueue.clear();
        excavationIndex = 0;
        miningCooldown = 0;
        excavationComplete = !clearArea.isEnabled();
        if (excavationComplete) return;
        long volume = (long) (maxLocal.getX() - minLocal.getX() + 1)
            * (maxLocal.getY() - minLocal.getY() + 1)
            * (maxLocal.getZ() - minLocal.getZ() + 1);
        if (volume <= 0 || volume > 2_000_000L) {
            excavationComplete = true;
            FourCrispClient.LOGGER.warn("[AutoSchematic] Skipping excavation for an oversized schematic bounds: {} blocks", volume);
            return;
        }
        for (int y = maxLocal.getY(); y >= minLocal.getY(); y--) {
            for (int x = minLocal.getX(); x <= maxLocal.getX(); x++) {
                for (int z = minLocal.getZ(); z <= maxLocal.getZ(); z++) {
                    excavationQueue.add(new BlockPos(x, y, z));
                }
            }
        }
    }

    private void handleTeleport() {
        if (!isEnabled() || !running || mc.player == null || lastValidPosition == null) return;
        Vec3d newPosition = mc.player.getEntityPos();
        FourCrispClient.LOGGER.info("[AutoSchematic] Teleport reset from {} to {}", lastValidPosition, newPosition);
        if (ignoreTeleport.isEnabled()) {
            mc.player.setPosition(lastValidPosition.x, lastValidPosition.y, lastValidPosition.z);
        } else if (origin != null) {
            BlockPos shift = mc.player.getBlockPos().subtract(BlockPos.ofFloored(lastValidPosition));
            origin = origin.add(shift);
            sortRemainingBlocks();
            lastValidPosition = newPosition;
        }
        teleportStatusTicks = 40;
        status = "TELEPORT RESET";
        saveProgress();
    }

    private void sortRemainingBlocks() {
        if (mc.player == null || currentIndex >= blocks.size()) return;
        blocks.subList(currentIndex, blocks.size()).sort(
            Comparator.comparingInt((SchematicBlock block) -> worldPosition(block.getLocalPos()).getY())
                .thenComparingDouble(block -> horizontalDistanceSquared(worldPosition(block.getLocalPos()), mc.player.getBlockPos())));
    }

    private double horizontalDistanceSquared(BlockPos first, BlockPos second) {
        long dx = (long) first.getX() - second.getX();
        long dz = (long) first.getZ() - second.getZ();
        return (double) dx * dx + (double) dz * dz;
    }

    private BlockPos worldPosition(BlockPos local) {
        int x = local.getX();
        int z = local.getZ();
        if (mirror.is("X")) x = -x;
        if (mirror.is("Z")) z = -z;
        switch (buildRotation.getValue()) {
            case "90" -> { int oldX = x; x = -z; z = oldX; }
            case "180" -> { x = -x; z = -z; }
            case "270" -> { int oldX = x; x = z; z = -oldX; }
            default -> {}
        }
        return origin.add(x, local.getY(), z);
    }

    private int findHotbarItem(Item item) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getStack(slot);
            if (!stack.isEmpty() && stack.getItem() == item) return slot;
        }
        return -1;
    }

    private void face(BlockPos target) {
        float[] rotations = RotationUtil.getRotations(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
        if (rotation.is("Smooth")) {
            mc.player.setYaw(mc.player.getYaw() + MathHelper.wrapDegrees(rotations[0] - mc.player.getYaw()) * 0.35f);
            mc.player.setPitch(mc.player.getPitch() + (rotations[1] - mc.player.getPitch()) * 0.35f);
        } else {
            mc.player.setYaw(rotations[0]);
            mc.player.setPitch(rotations[1]);
        }
    }

    private void releaseForward() {
        if (mc.options != null) mc.options.forwardKey.setPressed(false);
    }

    private void renderHud(DrawContext context) {
        if (!isEnabled() || schematicName.isEmpty()) return;
        int total = blocks.size();
        int remaining = Math.max(0, total - currentIndex);
        float ticksPerSecond = mc.world == null ? 20.0f : mc.world.getTickManager().getTickRate();
        double eta = remaining / (Math.max(1, blocksPerTick.getInt()) * Math.max(1.0f, ticksPerSecond));
        String displayStatus = teleportStatusTicks > 0 ? "TELEPORT RESET" : status;
        int x = 6, y = 24, width = 168, height = 43;
        context.fill(x, y, x + width, y + height, 0xCC101014);
        context.drawStrokedRectangle(x, y, width, height, 0xFFC9A84C);
        context.drawText(mc.textRenderer, schematicName, x + 5, y + 4, 0xFFFFD879, true);
        context.drawText(mc.textRenderer, currentIndex + "/" + total + "  ETA " + String.format("%.1fs", eta),
            x + 5, y + 16, 0xFFE6E6E6, false);
        int statusColor = "OBSTRUCTED".equals(displayStatus) ? 0xFFFF6666 : 0xFF8FD3A8;
        context.drawText(mc.textRenderer, displayStatus, x + 5, y + 28, statusColor, false);
    }

    private boolean resumeProgress() {
        if (!Files.isRegularFile(progressFile)) return false;
        try (Reader reader = Files.newBufferedReader(progressFile)) {
            JsonObject progress = JsonParser.parseReader(reader).getAsJsonObject();
            String name = progress.get("file").getAsString();
            BlockPos savedOrigin = new BlockPos(progress.get("x").getAsInt(),
                progress.get("y").getAsInt(), progress.get("z").getAsInt());
            loadSchematic(name, savedOrigin);
            currentIndex = MathHelper.clamp(progress.get("index").getAsInt(), 0, blocks.size());
            if (currentIndex >= blocks.size()) running = false;
            saveProgress();
            return !blocks.isEmpty();
        } catch (Exception exception) {
            FourCrispClient.LOGGER.warn("[AutoSchematic] Could not restore schematic progress", exception);
            return false;
        }
    }

    private void saveProgress() {
        if (schematicName.isEmpty() || origin == null) return;
        try {
            Files.createDirectories(progressFile.getParent());
            JsonObject progress = new JsonObject();
            progress.addProperty("file", fileNameForProgress());
            progress.addProperty("index", currentIndex);
            progress.addProperty("x", origin.getX());
            progress.addProperty("y", origin.getY());
            progress.addProperty("z", origin.getZ());
            try (Writer writer = Files.newBufferedWriter(progressFile)) {
                new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(progress, writer);
            }
        } catch (IOException exception) {
            FourCrispClient.LOGGER.warn("[AutoSchematic] Could not save schematic progress", exception);
        }
    }

    private String fileNameForProgress() {
        return schematicFileName;
    }

    private void selectFile(String filename) {
        for (String mode : fileName.getModes()) {
            if (mode.equalsIgnoreCase(filename) || mode.equalsIgnoreCase(filename.replace(".litematic", ""))) {
                fileName.setValue(mode);
                return;
            }
        }
    }

    private static String[] findSchematicNames() {
        Path directory = FabricLoader.getInstance().getGameDir().resolve("config/fourcrisp/schematics");
        try {
            Files.createDirectories(directory);
            try (var files = Files.list(directory)) {
                List<String> names = files.filter(path -> path.getFileName().toString().endsWith(".litematic"))
                    .map(path -> path.getFileName().toString())
                    .sorted(String.CASE_INSENSITIVE_ORDER).toList();
                if (!names.isEmpty()) return names.toArray(String[]::new);
            }
        } catch (IOException exception) {
            FourCrispClient.LOGGER.warn("[AutoSchematic] Could not list schematics", exception);
        }
        return new String[]{NONE};
    }

    @Override public Grade getGrade() { return Grade.S; }
}