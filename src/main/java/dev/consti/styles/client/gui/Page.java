package dev.consti.styles.client.gui;

/** Eine Menue-Kategorie. */
interface Page {
	/** Zeichnet in die Inhaltsflaeche. Rueckgabe: Gesamthoehe fuers Scrollen (0 = nicht scrollbar). */
	int render(Ui ui, int x, int y, int w, int h, int scroll);

	default boolean scroll(double mouseX, double mouseY, int direction) {
		return false;
	}
}
