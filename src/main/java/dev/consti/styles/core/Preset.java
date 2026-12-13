package dev.consti.styles.core;

public final class Preset {
	public enum Scope {
		ALL("Alles"), TOTEM("Totem"), KILL("Kill"), MIXER("Mixer");

		public final String label;

		Scope(String label) {
			this.label = label;
		}

		public boolean includes(Scope part) {
			return this == ALL || this == part;
		}
	}

	public String name;
	public Scope scope;
	public Config data;

	public Preset(String name, Scope scope, Config data) {
		this.name = name;
		this.scope = scope;
		this.data = data;
	}

	boolean valid() {
		return name != null && scope != null && data != null;
	}
}
