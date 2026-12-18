package dev.crisp.module.setting;
public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, int def) { super(name, def); }
    public int getR() { return (value >> 16) & 0xFF; }
    public int getG() { return (value >> 8) & 0xFF; }
    public int getB() { return value & 0xFF; }
    public int getA() { return (value >> 24) & 0xFF; }
    @Override public String serialize() { return Integer.toHexString(value); }
    @Override public void deserialize(String s) {
        try { value = (int) Long.parseLong(s, 16); } catch (Exception ignored) {}
    }
}
