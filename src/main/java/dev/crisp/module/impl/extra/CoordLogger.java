package dev.crisp.module.impl.extra;
import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventKey;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.BooleanSetting;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
public class CoordLogger extends Module {
    private final BooleanSetting autoBases  = addBool("Auto-log bases", true);
    private final BooleanSetting autoFarms  = addBool("Auto-log farms", true);
    private final Path logFile = FabricLoader.getInstance().getGameDir().resolve("fourcrisp/coords.txt");
    public CoordLogger() { super("Coordinate Logger", "Logs important coords with timestamps. Bind a key to save current pos.", Category.EXTRA); }
    @Override protected void onSubscribe(EventBus bus) {
        bus.subscribe(EventKey.class, e -> {
            if (e.getKey() == getKeyCode() && mc.player != null) {
                log("Manual", mc.player.getX(), mc.player.getY(), mc.player.getZ(), "Manual save");
            }
        });
    }
    public void log(String type, double x, double y, double z, String note) {
        String entry = String.format("[%s] %s  X:%.0f Y:%.0f Z:%.0f  %s%n", LocalDateTime.now(), type, x, y, z, note);
        try { Files.createDirectories(logFile.getParent()); Files.writeString(logFile, entry, StandardOpenOption.APPEND, StandardOpenOption.CREATE); }
        catch (Exception ex) { FourCrispClient.LOGGER.warn("CoordLogger write failed: {}", ex.getMessage()); }
    }
    @Override public Grade getGrade() { return Grade.S; }
}
