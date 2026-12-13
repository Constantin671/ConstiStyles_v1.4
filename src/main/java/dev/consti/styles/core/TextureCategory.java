package dev.consti.styles.core;

import java.util.regex.Pattern;

public enum TextureCategory {
	ALL("Alle"), ITEMS("Items"), BLOCKS("Blöcke"), WEAPONS("Waffen"), ARMOR("Rüstung"), GUI("GUI"), OTHER("Sonst");

	private static final Pattern WEAPON = Pattern.compile(
			"(^|_)(sword|bow|crossbow|trident|mace|spear|arrow|axe)(_|$)");
	private static final Pattern ARMOR_ITEM = Pattern.compile("(^|_)(helmet|chestplate|leggings|boots|elytra|shield)(_|$)");

	public final String label;

	TextureCategory(String label) {
		this.label = label;
	}

	/** Ordnet einen Pfad wie assets/minecraft/textures/item/iron_sword.png ein. */
	public static TextureCategory of(String path) {
		int start = path.indexOf("/textures/");
		if (start < 0) return OTHER;
		String rest = path.substring(start + "/textures/".length());
		String file = rest.substring(rest.lastIndexOf('/') + 1).replace(".png", "");
		if (rest.startsWith("gui/")) return GUI;
		if (rest.startsWith("models/armor/") || rest.startsWith("entity/equipment/")) return ARMOR;
		if (rest.startsWith("block/")) return BLOCKS;
		if (rest.startsWith("item/")) {
			if (WEAPON.matcher(file).find()) return WEAPONS;
			if (ARMOR_ITEM.matcher(file).find()) return ARMOR;
			return ITEMS;
		}
		if (rest.startsWith("entity/trident") || rest.startsWith("entity/projectiles/")) return WEAPONS;
		if (rest.startsWith("entity/shield") || rest.startsWith("entity/elytra")) return ARMOR;
		return OTHER;
	}
}
