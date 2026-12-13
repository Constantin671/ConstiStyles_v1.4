package dev.consti.styles.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.consti.styles.client.ConstiStylesClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Das Consti-Styles-Menue. */
public final class ConstiScreen extends Screen {
	private static final String[] TABS = {"Meine Styles", "Texturepack Mixer", "Totem Pop", "Kill Effects", "Pet", "Presets", "Settings"};
	private static int tab = 0;

	private final Screen parent;
	private final Ui ui = new Ui();
	private final Previews previews = new Previews();
	private final long openedAt = System.currentTimeMillis();
	private Page[] pages;
	private EditBox search;
	private EditBox presetName;
	private EditBox petName;
	private SettingsPage settings;
	private int scroll;
	private int maxScroll;

	public ConstiScreen(Screen parent) {
		super(Component.literal("Consti Styles"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		String oldSearch = search == null ? "" : search.getValue();
		String oldName = presetName == null ? "" : presetName.getValue();
		search = new EditBox(font, 0, 0, 100, 14, Component.literal("Suche"));
		search.setMaxLength(100);
		search.setHint(Component.literal("Suchen..."));
		search.setValue(oldSearch);
		presetName = new EditBox(font, 0, 0, 100, 16, Component.literal("Preset-Name"));
		presetName.setMaxLength(32);
		presetName.setHint(Component.literal("Preset-Name..."));
		presetName.setValue(oldName);
		petName = new EditBox(font, 0, 0, 100, 16, Component.literal("Pet-Name"));
		petName.setMaxLength(32);
		petName.setHint(Component.literal("Name deines Pets..."));
		petName.setValue(ConstiStylesClient.store().config().pet.name);
		addRenderableWidget(petName);
		addRenderableWidget(search);
		addRenderableWidget(presetName);
		settings = new SettingsPage();
		pages = new Page[] {new StylesPage(previews), new MixerPage(search, previews), new TotemPage(), new KillPage(), new PetPage(petName), new PresetsPage(presetName), settings};
		if (ConstiStylesClient.mixer().revision() == 0) ConstiStylesClient.mixer().scan();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, width, height, Theme.BACKDROP);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		boolean animate = ConstiStylesClient.store().config().uiAnimations;
		Theme.setAccent(ConstiStylesClient.store().config().accentColor);
		ui.begin(graphics, font, mouseX, mouseY, animate);
		float open = animate ? Math.min(1f, (System.currentTimeMillis() - openedAt) / 220f) : 1f;
		float eased = 1f - (1f - open) * (1f - open) * (1f - open);

		int w = Math.min(470, width - 12);
		int h = Math.min(270, height - 12);
		int x = (width - w) / 2;
		int y = (height - h) / 2 + (int) ((1f - eased) * 24);
		int side = Math.max(86, Math.min(108, w / 4));

		ui.glow(x, y, w, h, 9, 0.8f * eased);
		ui.round(x - 1, y - 1, w + 2, h + 2, 9, Theme.accentDark);
		ui.round(x, y, w, h, 8, Theme.PANEL);
		ui.round(x + 3, y + 3, side, h - 6, 6, Theme.SIDEBAR);
		ui.text("CONSTI", x + 11, y + 11, Theme.accent);
		ui.text("STYLES", x + 11 + font.width("CONSTI "), y + 11, Theme.TEXT);
		graphics.fill(x + 11, y + 23, x + side - 5, y + 24, Theme.accent);
		for (int i = 0; i < TABS.length; i++) {
			int index = i;
			String label = i == 1 && font.width(TABS[1]) > side - 14 ? "Pack Mixer" : TABS[i];
			ui.button("tab." + i, x + 7, y + 31 + i * 23, side - 8, 19, label, tab == i, () -> {
				tab = index;
				scroll = 0;
				settings.waitingForKey = false;
			});
		}
		ui.button("done", x + 7, y + h - 24, side - 8, 17, "Fertig", false, this::onClose);

		int cx = x + side + 11;
		int cy = y + 9;
		int cw = w - side - 19;
		int ch = h - 17;
		ui.text(TABS[tab], cx, cy, Theme.accent);
		cy += 14;
		ch -= 14;

		search.visible = tab == 1;
		presetName.visible = tab == 5;
		petName.visible = tab == 4;
		if (tab == 4) place(petName, cx, cy, cw, 16);
		if (!petName.visible) petName.setFocused(false);
		if (tab == 1) {
			int left = MixerPage.leftWidth(cw);
			int right = MixerPage.rightWidth(cw);
			place(search, cx + left + 4, cy + 19, cw - left - right - 8, 14);
		}
		if (tab == 5) place(presetName, cx, cy, cw, 16);
		if (!search.visible) search.setFocused(false);
		if (!presetName.visible) presetName.setFocused(false);

		boolean clip = tab == 2 || tab == 3 || tab == 6;
		if (clip) ui.clip(cx - 2, cy, cx + cw + 2, cy + ch);
		int total = pages[tab].render(ui, cx, cy, cw, ch, scroll);
		if (clip) ui.unclip();
		maxScroll = Math.max(0, total - ch);
		scroll = Math.min(scroll, maxScroll);
		if (maxScroll > 0) {
			int bar = Math.max(12, ch * ch / total);
			ui.round(x + w - 5, cy + (ch - bar) * scroll / maxScroll, 3, bar, 1, Theme.accent);
		}
		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}

	private static void place(EditBox box, int x, int y, int w, int h) {
		box.setX(x);
		box.setY(y);
		box.setWidth(w);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		if (event.button() != 0) return false;
		setFocused(null);
		return ui.click(event.x(), event.y());
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		return ui.drag(event.x()) || super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return ui.release() || super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		int direction = -(int) Math.signum(deltaY);
		if (pages[tab].scroll(mouseX, mouseY, direction)) return true;
		scroll = Math.max(0, Math.min(maxScroll, scroll + direction * 18));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (settings.waitingForKey) {
			settings.waitingForKey = false;
			if (event.key() != GLFW.GLFW_KEY_ESCAPE) {
				ConstiStylesClient.menuKey().setKey(InputConstants.Type.KEYSYM.getOrCreate(event.key()));
				KeyMapping.resetMapping();
				Minecraft.getInstance().options.save();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(parent);
	}

	@Override
	public void removed() {
		previews.clear();
		ConstiStylesClient.store().save();
	}
}
