package dev.consti.styles.core;

import java.util.List;

/** Auswaehlbare Mobs. id = Minecraft-Registry-Name. */
public record PetMob(String id, String label, boolean flying) {
	public static final List<PetMob> ALL = List.of(
			walk("pig", "Schwein"), walk("cow", "Kuh"), walk("sheep", "Schaf"), walk("chicken", "Huhn"),
			walk("wolf", "Wolf"), walk("cat", "Katze"), walk("fox", "Fuchs"), walk("rabbit", "Hase"),
			walk("frog", "Frosch"), walk("axolotl", "Axolotl"), walk("panda", "Panda"), walk("polar_bear", "Eisbär"),
			walk("turtle", "Schildkröte"), walk("goat", "Ziege"), walk("camel", "Kamel"), walk("sniffer", "Schnüffler"),
			walk("armadillo", "Gürteltier"), walk("creeper", "Creeper"), walk("zombie", "Zombie"),
			walk("skeleton", "Skelett"), walk("spider", "Spinne"), walk("enderman", "Enderman"),
			walk("slime", "Schleim"), walk("iron_golem", "Eisengolem"), walk("snow_golem", "Schneegolem"),
			walk("villager", "Dorfbewohner"), walk("warden", "Wärter"), fly("bee", "Biene"), fly("allay", "Allay"),
			fly("parrot", "Papagei"));

	private static PetMob walk(String id, String label) {
		return new PetMob(id, label, false);
	}

	private static PetMob fly(String id, String label) {
		return new PetMob(id, label, true);
	}

	public static PetMob byId(String id) {
		for (PetMob mob : ALL) {
			if (mob.id.equals(id)) return mob;
		}
		return ALL.get(0);
	}
}
