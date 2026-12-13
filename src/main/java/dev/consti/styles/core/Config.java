package dev.consti.styles.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Alle gespeicherten Einstellungen. {@link #sanitize()} repariert fehlende oder ungueltige Werte. */
public final class Config {
	public boolean uiAnimations = true;
	/** Akzentfarbe des Menues. */
	public int accentColor = 0xFF8C1A;
	public Totem totem = new Totem();
	public Kill kill = new Kill();
	public Chams chams = new Chams();
	public Pet pet = new Pet();
	public Mixer mixer = new Mixer();

	public static final class Totem {
		public boolean enabled = true;
		public boolean replaceVanilla = true;
		public TotemStyle style = TotemStyle.SPIN;
		public int color = 0xFF8C1A;
		public float size = 1.0f;
		public float speed = 1.0f;
		public boolean particles = true;
		public boolean worldParticles = true;
		public TotemSound sound = TotemSound.TOTEM;
		public float volume = 0.8f;
	}

	public static final class Chams {
		public boolean enabled = true;
		/** Auch beim eigenen Pop eine Figur zeigen. */
		public boolean self = false;
		public int color = 0xFF8C1A;
		public float duration = 1.5f;
	}

	public static final class Pet {
		public boolean enabled = false;
		public String mob = "pig";
		public String name = "";
		public float size = 0.4f;
	}

	public static final class Kill {
		public boolean enabled = true;
		public boolean playersOnly = false;
		public boolean sound = false;
		public int color = 0xFF8C1A;
	}

	public static final class Mixer {
		/** Dateinamen der Packs, erster Eintrag hat die hoechste Prioritaet. */
		public List<String> order = new ArrayList<>();
		public List<String> enabled = new ArrayList<>();
		/** Texturpfad -> Pack, aus dem genau diese Textur kommt. */
		public Map<String, String> overrides = new LinkedHashMap<>();
	}

	public Config sanitize() {
		accentColor &= 0xFFFFFF;
		if (totem == null) totem = new Totem();
		if (kill == null) kill = new Kill();
		if (mixer == null) mixer = new Mixer();
		if (chams == null) chams = new Chams();
		if (pet == null) pet = new Pet();
		pet.mob = PetMob.byId(pet.mob).id();
		if (pet.name == null) pet.name = "";
		if (pet.name.length() > 32) pet.name = pet.name.substring(0, 32);
		pet.size = clamp(pet.size, 0.2f, 0.8f);
		chams.color &= 0xFFFFFF;
		chams.duration = clamp(chams.duration, 0.5f, 4f);
		if (totem.style == null) totem.style = TotemStyle.SPIN;
		if (totem.sound == null) totem.sound = TotemSound.TOTEM;
		totem.color &= 0xFFFFFF;
		totem.size = clamp(totem.size, 0.4f, 2.5f);
		totem.speed = clamp(totem.speed, 0.4f, 2.5f);
		totem.volume = clamp(totem.volume, 0f, 1f);
		kill.color &= 0xFFFFFF;
		if (mixer.order == null) mixer.order = new ArrayList<>();
		if (mixer.enabled == null) mixer.enabled = new ArrayList<>();
		if (mixer.overrides == null) mixer.overrides = new LinkedHashMap<>();
		mixer.order.removeIf(s -> s == null);
		mixer.enabled.removeIf(s -> s == null);
		mixer.overrides.values().removeIf(s -> s == null);
		return this;
	}

	static float clamp(float v, float min, float max) {
		if (Float.isNaN(v)) return min;
		return Math.max(min, Math.min(max, v));
	}
}
