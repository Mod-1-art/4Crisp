package dev.crisp.module.setting;
public class SliderSetting extends Setting<Double> {
    private final double min, max;
    public SliderSetting(String name, double def, double min, double max) {
        super(name, def); this.min = min; this.max = max;
    }
    public double getMin()   { return min; }
    public double getMax()   { return max; }
    public float  getFloat() { return value.floatValue(); }
    public int    getInt()   { return value.intValue(); }
    @Override public String serialize() { return value.toString(); }
    @Override public void deserialize(String s) {
        try { value = Math.max(min, Math.min(max, Double.parseDouble(s))); } catch (Exception ignored) {}
    }
}
