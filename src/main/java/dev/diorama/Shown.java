package dev.diorama;

import net.minecraft.client.gui.components.AbstractWidget;

/** Whether a widget is shown: a public field until 26.4, accessors from then on. */
public final class Shown {
	private Shown() {
	}

	public static boolean of(AbstractWidget widget) {
		//? if >=26.4 {
		/*return widget.isVisible();
		*///?} else {
		return widget.visible;
		//?}
	}

	public static void set(AbstractWidget widget, boolean shown) {
		//? if >=26.4 {
		/*widget.setVisible(shown);
		*///?} else {
		widget.visible = shown;
		//?}
	}
}
