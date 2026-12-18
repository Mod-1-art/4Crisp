package dev.crisp.module.category;

public enum Category {
    COMBAT("Combat", "⚔"),
    MOVEMENT("Movement", "🏃"),
    RENDER("Render", "👁"),
    AESTHETIC("Aesthetic", "✨"),
    EXPLORE("Explore", "🗺"),
    EXTRA("Extra", "🔧");

    private final String name;
    private final String icon;

    Category(String name, String icon) { this.name = name; this.icon = icon; }
    public String getName() { return name; }
    public String getIcon() { return icon; }
}
