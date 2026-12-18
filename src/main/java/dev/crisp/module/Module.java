package dev.crisp.module;

import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.event.bus.EventListener;
import dev.crisp.event.Event;
import dev.crisp.module.category.Category;
import dev.crisp.module.setting.*;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public abstract class Module {

    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private boolean enabled = false;
    private final BooleanSetting autoDisableOnFlag;
    private int keyCode = GLFW.GLFW_KEY_UNKNOWN;
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean minimumSettingsAdded;

    public Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.autoDisableOnFlag = addBool("Auto-Disable On Flag", true);
        registerSettings();
    }

    // ── Lifecycle ──────────────────────────────────────────────
    protected void registerSettings() {}
    protected void onEnable()  {}
    protected void onDisable() {}
    protected void onTick()    {}

    // ── Toggle ─────────────────────────────────────────────────
    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean e) {
        if (enabled == e) return;
        enabled = e;
        if (enabled) {
            subscribe();
            onEnable();
            FourCrispClient.getInstance().getHudManager().onModuleToggle(this, true);
        } else {
            unsubscribe();
            onDisable();
            FourCrispClient.getInstance().getHudManager().onModuleToggle(this, false);
        }
        FourCrispClient.getInstance().getConfigManager().save();
    }

    // ── Event auto-subscribe ───────────────────────────────────
    private void subscribe() {
        EventBus bus = FourCrispClient.getInstance().getEventBus();
        bus.subscribeOwned(this, () -> onSubscribe(bus));
    }

    private void unsubscribe() {
        FourCrispClient.getInstance().getEventBus().unsubscribeOwned(this);
        onUnsubscribe();
    }

    protected void onSubscribe(EventBus bus)   {}
    protected void onUnsubscribe()             {}

    // ── Settings helpers ───────────────────────────────────────
    protected BooleanSetting addBool(String name, boolean def) {
        BooleanSetting s = new BooleanSetting(name, def);
        settings.add(s); return s;
    }
    protected SliderSetting addSlider(String name, double def, double min, double max) {
        SliderSetting s = new SliderSetting(name, def, min, max);
        settings.add(s); return s;
    }
    protected ModeSetting addMode(String name, String[] modes, String def) {
        ModeSetting s = new ModeSetting(name, modes, def);
        settings.add(s); return s;
    }
    protected ColorSetting addColor(String name, int def) {
        ColorSetting s = new ColorSetting(name, def);
        settings.add(s); return s;
    }

    // ── Getters ────────────────────────────────────────────────
    public String   getName()        { return name; }
    public String   getDescription() { return description; }
    public Category getCategory()    { return category; }
    public boolean  isEnabled()      { return enabled; }
    public BooleanSetting getAutoDisableOnFlag() { return autoDisableOnFlag; }
    public int      getKeyCode()     { return keyCode; }
    public void     setKeyCode(int k){ this.keyCode = k; }
    public List<Setting<?>> getSettings() {
        if (!minimumSettingsAdded) {
            addCategoryDefaults();
            minimumSettingsAdded = true;
        }
        return settings;
    }

    private void addCategoryDefaults() {
        String[] names = switch (category) {
            case AESTHETIC -> new String[]{"Color", "Opacity", "Style"};
            case COMBAT -> new String[]{"Range", "Delay", "Mode"};
            case MOVEMENT -> new String[]{"Speed", "Mode"};
            case RENDER -> new String[]{"Color", "Size", "Range"};
            case EXPLORE -> new String[]{"Range", "Interval"};
            default -> new String[]{"Mode", "Enabled"};
        };
        for (String name : names) {
            if (settings.stream().anyMatch(setting -> setting.getName().equalsIgnoreCase(name))) continue;
            switch (name) {
                case "Color" -> addColor(name, 0xFFFFFFFF);
                case "Opacity" -> addSlider(name, 1.0, 0.0, 1.0);
                case "Style" -> addMode(name, new String[]{"Default", "Soft", "Sharp"}, "Default");
                case "Range" -> addSlider(name, 4.5, 1.0, 6.0);
                case "Delay", "Interval" -> addSlider(name, 3.0, 0.0, 20.0);
                case "Mode" -> addMode(name, new String[]{"Default", "Alternate"}, "Default");
                case "Speed" -> addSlider(name, 0.5, 0.1, 2.0);
                case "Size" -> addSlider(name, 1.0, 0.1, 5.0);
                case "Enabled" -> addBool(name, true);
                default -> {}
            }
        }
    }

    // ── Grade (for GUI display) ────────────────────────────────
    public enum Grade { S, A, B, WIP }
    public Grade getGrade() { return Grade.S; }
}
