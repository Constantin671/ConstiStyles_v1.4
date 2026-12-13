package dev.consti.styles.core;

/** Animationsstile. Jeder Stil ist eine reine Funktion des Fortschritts 0..1. */
public enum TotemStyle {
	SPIN("Spin"), PULSE("Puls"), BURST("Burst"), RISE("Aufstieg"), GLITCH("Glitch"), ORBIT("Orbit");

	public final String label;

	TotemStyle(String label) {
		this.label = label;
	}

	/** dx/dy relativ zur Bildschirmhoehe, scale als Faktor, rotation im Bogenmass. */
	public record Frame(float dx, float dy, float scale, float rotation) {
	}

	public Frame frame(float t) {
		t = Math.max(0f, Math.min(1f, t));
		float in = easeOutBack(Math.min(1f, t / 0.25f));
		float out = t > 0.75f ? 1f - (t - 0.75f) / 0.25f : 1f;
		float env = Math.max(0f, in * out);
		float tau = (float) (Math.PI * 2);
		return switch (this) {
			case SPIN -> new Frame(0, 0, env, (1f - (1f - t) * (1f - t)) * tau * 2);
			case PULSE -> new Frame(0, 0, env * (1f + 0.18f * (float) Math.sin(t * tau * 4)), 0);
			case BURST -> new Frame(0, 0, env * (1.8f - 0.8f * Math.min(1f, t * 3)), (float) Math.sin(t * tau * 2) * 0.15f);
			case RISE -> new Frame(0, 0.35f - 0.55f * t, env, (float) Math.sin(t * tau) * 0.3f);
			case GLITCH -> {
				int step = (int) (t * 30);
				float jitter = t < 0.6f ? 0.025f : 0.006f;
				yield new Frame(noise(step) * jitter, noise(step + 77) * jitter, env, noise(step + 13) * 0.2f);
			}
			case ORBIT -> {
				float radius = 0.22f * (1f - t);
				yield new Frame((float) Math.cos(t * tau * 2) * radius, (float) Math.sin(t * tau * 2) * radius, env, t * tau);
			}
		};
	}

	static float easeOutBack(float x) {
		float c = 1.70158f;
		float y = x - 1f;
		return 1f + (c + 1f) * y * y * y + c * y * y;
	}

	private static float noise(int n) {
		int h = n * 374761393;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h >>> 8) & 0xFFFF) / 32767.5f - 1f;
	}
}
