package de.raezept;

import org.bukkit.Material;

import java.util.Locale;

public enum Category {
    ALL, BUILDING, DECORATION, REDSTONE, TRANSPORT, FOOD, TOOLS, PVP, BREWING, MISC;

    public String label(Lang lang) {
        return switch (this) {
            case ALL -> lang.de() ? "Alle" : "All";
            case BUILDING -> lang.de() ? "Bauen" : "Building";
            case DECORATION -> lang.de() ? "Dekoration" : "Decoration";
            case REDSTONE -> "Redstone";
            case TRANSPORT -> lang.de() ? "Transport" : "Transportation";
            case FOOD -> lang.de() ? "Nahrung" : "Food";
            case TOOLS -> lang.de() ? "Werkzeuge" : "Tools";
            case PVP -> "PvP";
            case BREWING -> lang.de() ? "Brauen" : "Brewing";
            case MISC -> lang.de() ? "Sonstiges" : "Miscellaneous";
        };
    }

    public static Category guess(Material material) {
        String n = material.name().toLowerCase(Locale.ROOT);
        if (n.contains("sword") || n.contains("armor") || n.contains("helmet") || n.contains("chestplate")
                || n.contains("leggings") || n.contains("boots") || n.contains("bow") || n.contains("arrow")
                || n.contains("shield") || n.contains("trident") || n.contains("mace") || n.contains("totem")) return PVP;
        if (n.contains("potion") || n.contains("brewing") || n.contains("blaze") || n.contains("nether_wart")) return BREWING;
        if (material.isEdible() || n.contains("cake") || n.contains("stew") || n.contains("soup")) return FOOD;
        if (n.contains("pickaxe") || n.contains("axe") || n.contains("shovel") || n.contains("hoe")
                || n.contains("fishing_rod") || n.contains("shears") || n.contains("flint_and_steel")) return TOOLS;
        if (n.contains("rail") || n.contains("minecart") || n.contains("boat") || n.contains("saddle")) return TRANSPORT;
        if (n.contains("redstone") || n.contains("repeater") || n.contains("comparator") || n.contains("piston")
                || n.contains("observer") || n.contains("hopper") || n.contains("dispenser") || n.contains("dropper")) return REDSTONE;
        if (material.isBlock()) return BUILDING;
        return MISC;
    }
}
