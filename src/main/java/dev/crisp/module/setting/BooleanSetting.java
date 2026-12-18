package dev.crisp.module.setting;
public class BooleanSetting extends Setting<Boolean> {
    public BooleanSetting(String name, boolean def) { super(name, def); }
    public boolean isEnabled() { return value; }
    public void toggle() { value = !value; }
    @Override public String serialize() { return value.toString(); }
    @Override public void deserialize(String s) { value = Boolean.parseBoolean(s); }
}
