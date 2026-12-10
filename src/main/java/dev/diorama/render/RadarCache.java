//? if >=1.21.6 {
package dev.diorama.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/**
 * Quasar MC: the minimap's radar (mob and player icons, item pictures, names) drawn at a capped rate.
 * On a refresh frame what the radar adds to the GUI is recorded; on the frames in between the same
 * pieces are handed to the GUI again, which costs almost nothing. The map itself still draws every
 * frame. Measured before: the radar was ~10 % of the render thread at 400+ FPS.
 */
public final class RadarCache {
	private RadarCache() {}

	private enum Kind { ELEMENT, TEXT, ITEM, BLIT, GLYPH, PIP }

	private record Op(Kind kind, GuiRenderState target, Object state) {}

	/** The recording in progress, or null. Set while a radar pass draws on a refresh frame. */
	public static List<Op> recording;

	private static final List<List<Op>> PASSES = List.of(new ArrayList<>(), new ArrayList<>());
	private static long lastRefresh;
	private static long lastKey = Long.MIN_VALUE;

	/**
	 * Whether this frame redraws the radar. {@code fps} 0 = every frame. {@code key} folds in everything that moves
	 * the radar's place or picture other than time (minimap place and size, turn, layer, GUI size): a change redraws at once.
	 */
	public static boolean refresh(int fps, long key) {
		long now = System.nanoTime();
		if (fps <= 0 || key != lastKey || now - lastRefresh >= 1_000_000_000L / fps) {
			lastRefresh = now;
			lastKey = key;
			return true;
		}
		return false;
	}

	/** Forgets what was recorded (minimap not drawn, world left): the next frame draws afresh. */
	public static void clear() {
		for (List<Op> pass : PASSES) pass.clear();
		lastKey = Long.MIN_VALUE;
	}

	/** Runs radar pass {@code pass} (0 = mobs and items, 1 = players): drawn and recorded when fresh, replayed otherwise. */
	public static void pass(int pass, boolean fresh, Runnable draw) {
		List<Op> ops = PASSES.get(pass);
		if (fresh) {
			ops.clear();
			recording = ops;
			try {
				draw.run();
			} finally {
				recording = null;
			}
			return;
		}
		for (Op op : ops) {
			switch (op.kind()) {
				case ELEMENT -> op.target().addGuiElement((GuiElementRenderState) op.state());
				case TEXT -> op.target().addText((GuiTextRenderState) op.state());
				case ITEM -> op.target().addItem((GuiItemRenderState) op.state());
				case BLIT -> op.target().addBlitToCurrentLayer((net.minecraft.client.renderer.state.gui.BlitRenderState) op.state());
				case GLYPH -> op.target().addGlyphToCurrentLayer((GuiElementRenderState) op.state());
				case PIP -> op.target().addPicturesInPictureState((PictureInPictureRenderState) op.state());
			}
		}
	}

	// called by GuiRenderStateRecorderMixin
	public static void element(GuiRenderState target, Object state) { add(Kind.ELEMENT, target, state); }
	public static void text(GuiRenderState target, Object state) { add(Kind.TEXT, target, state); }
	public static void item(GuiRenderState target, Object state) { add(Kind.ITEM, target, state); }
	public static void blit(GuiRenderState target, Object state) { add(Kind.BLIT, target, state); }
	public static void glyph(GuiRenderState target, Object state) { add(Kind.GLYPH, target, state); }
	public static void pip(GuiRenderState target, Object state) { add(Kind.PIP, target, state); }

	private static void add(Kind kind, GuiRenderState target, Object state) {
		List<Op> r = recording;
		if (r != null) r.add(new Op(kind, target, state));
	}
}
//?}
