package dev.consti.styles.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;

/**
 * Kleines Widget-System: Jedes Bild zeichnet die Elemente neu und merkt sich ihre Klickflaechen.
 */
final class Ui {
	private record Hit(int x0, int y0, int x1, int y1, Runnable click, DoubleConsumer drag) {
	}

	private final List<Hit> hits = new ArrayList<>();
	private final Map<String, Float> hover = new HashMap<>();
	private Hit dragging;

	GuiGraphicsExtractor g;
	Font font;
	int mouseX;
	int mouseY;
	boolean animate = true;
	private float step = 1f;
	private long lastFrame = System.nanoTime();
	private int clipTop = Integer.MIN_VALUE;
	private int clipBottom = Integer.MAX_VALUE;

	void begin(GuiGraphicsExtractor graphics, Font textFont, int mx, int my, boolean animations) {
		g = graphics;
		font = textFont;
		mouseX = mx;
		mouseY = my;
		animate = animations;
		long now = System.nanoTime();
		step = animate ? Math.min(1f, (now - lastFrame) / 90_000_000f) : 1f;
		lastFrame = now;
		hits.clear();
	}

	void clip(int x0, int y0, int x1, int y1) {
		clipTop = y0;
		clipBottom = y1;
		g.enableScissor(x0, y0, x1, y1);
	}

	void unclip() {
		clipTop = Integer.MIN_VALUE;
		clipBottom = Integer.MAX_VALUE;
		g.disableScissor();
	}

	boolean over(int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h
				&& mouseY >= clipTop && mouseY < clipBottom;
	}

	private void hit(int x, int y, int w, int h, Runnable click, DoubleConsumer drag) {
		int top = Math.max(y, clipTop);
		int bottom = Math.min(y + h, clipBottom);
		if (bottom > top) hits.add(new Hit(x, top, x + w, bottom, click, drag));
	}

	void region(int x, int y, int w, int h, Runnable click) {
		hit(x, y, w, h, click, null);
	}

	void dragArea(int x, int y, int w, int h, DoubleConsumer drag) {
		hit(x, y, w, h, null, drag);
	}

	boolean click(double mx, double my) {
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (mx >= h.x0 && mx < h.x1 && my >= h.y0 && my < h.y1) {
				if (h.drag != null) {
					dragging = h;
					h.drag.accept(mx);
				} else {
					h.click.run();
				}
				return true;
			}
		}
		return false;
	}

	boolean drag(double mx) {
		if (dragging == null) return false;
		dragging.drag.accept(mx);
		return true;
	}

	boolean release() {
		boolean was = dragging != null;
		dragging = null;
		return was;
	}

	private float fade(String key, boolean on) {
		float value = hover.getOrDefault(key, 0f);
		value = on ? Math.min(1f, value + step) : Math.max(0f, value - step);
		hover.put(key, value);
		return value;
	}

	void round(int x, int y, int w, int h, int radius, int color) {
		int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
		for (int i = 0; i < r; i++) {
			double d = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
		}
		g.fill(x, y + r, x + w, y + h - r, color);
	}

	void glow(int x, int y, int w, int h, int radius, float strength) {
		if (strength <= 0) return;
		for (int i = 3; i >= 1; i--) {
			int alpha = (int) (strength * (70 - i * 18));
			round(x - i, y - i, w + i * 2, h + i * 2, radius + i, (alpha << 24) | (Theme.accent & 0xFFFFFF));
		}
	}

	void text(String value, int x, int y, int color) {
		g.text(font, value, x, y, color, false);
	}

	String fit(String value, int width) {
		if (font.width(value) <= width) return value;
		return font.plainSubstrByWidth(value, Math.max(0, width - font.width(".."))) + "..";
	}

	/** Zeigt bei Platzmangel das Ende, z. B. den Dateinamen. */
	String fitEnd(String value, int width) {
		if (font.width(value) <= width) return value;
		int start = 0;
		while (start < value.length() && font.width(".." + value.substring(start)) > width) start++;
		return ".." + value.substring(start);
	}

	void button(String key, int x, int y, int w, int h, String label, boolean active, Runnable action) {
		float f = fade(key, over(x, y, w, h));
		glow(x, y, w, h, 5, active ? 1f : f * 0.6f);
		int base = active ? Theme.accent : Theme.mix(Theme.ELEMENT, Theme.HOVER, f);
		round(x, y, w, h, 5, base);
		String shown = fit(label, w - 4);
		text(shown, x + (w - font.width(shown)) / 2, y + (h - 8) / 2, active ? Theme.onAccent : Theme.TEXT);
		hit(x, y, w, h, action, null);
	}

	void toggle(String key, int x, int y, int w, String label, boolean value, Runnable action) {
		float f = fade(key, value);
		text(fit(label, w - 30), x, y + 3, Theme.TEXT);
		int sx = x + w - 26;
		round(sx, y + 1, 24, 12, 6, Theme.mix(Theme.ELEMENT, Theme.accentDark, f));
		round(sx + 2 + (int) (12 * f), y + 3, 8, 8, 4, Theme.mix(Theme.MUTED, Theme.accent, f));
		hit(x, y, w, 14, action, null);
	}

	void slider(int x, int y, int w, String label, float value, float min, float max, String shown, DoubleConsumer set) {
		text(fit(label, w - 40), x, y, Theme.MUTED);
		text(shown, x + w - font.width(shown), y, Theme.TEXT);
		float part = Math.max(0f, Math.min(1f, (value - min) / (max - min)));
		round(x, y + 11, w, 4, 2, Theme.ELEMENT);
		round(x, y + 11, Math.max(4, (int) (w * part)), 4, 2, Theme.accent);
		round(x + (int) ((w - 7) * part), y + 9, 7, 8, 3, Theme.TEXT);
		hit(x, y + 7, w, 12, null, mx -> set.accept(min + (max - min) * Math.max(0, Math.min(1, (mx - x) / w))));
	}
}
