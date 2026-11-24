package com.example.midterm_mobile.model;

public enum StadiumZone {
    ESTE("Este", "VIP", "VIP", 500_000L, "Este · VIP", 0xFFD97706, 0xFFFEF3C7, 0),
    SUR("Sur", "Standing", "STG", 150_000L, "Sur · Standing", 0xFF7C3AED, 0xFFEDE9FE, 1),
    OESTE("Oeste", "Standard A", "STD-A", 250_000L, "Oeste · Std A", 0xFF3B38F5, 0xFFE0E7FF, 2),
    NORTE("Norte", "Standard B", "STD-B", 250_000L, "Norte · Std B", 0xFF2563EB, 0xFFDBEAFE, 3);

    private final String key;
    private final String tier;
    private final String prefix;
    private final long price;
    private final String label;
    private final int colorInt;
    private final int badgeBgInt;
    private final int standIndex;

    StadiumZone(
            String key,
            String tier,
            String prefix,
            long price,
            String label,
            int colorInt,
            int badgeBgInt,
            int standIndex
    ) {
        this.key = key;
        this.tier = tier;
        this.prefix = prefix;
        this.price = price;
        this.label = label;
        this.colorInt = colorInt;
        this.badgeBgInt = badgeBgInt;
        this.standIndex = standIndex;
    }

    public String getKey() {
        return key;
    }

    public String getTier() {
        return tier;
    }

    public String getPrefix() {
        return prefix;
    }

    public long getPrice() {
        return price;
    }

    public String getLabel() {
        return label;
    }

    public int getColorInt() {
        return colorInt;
    }

    public int getBadgeBgInt() {
        return badgeBgInt;
    }

    public int getStandIndex() {
        return standIndex;
    }
}
