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

	enum Kind { ELEMENT, TEXT, ITEM, BLIT, GLYPH, PIP }

	record Op(Kind kind, GuiRenderState target, Object state) {
		/** Where this piece lands on screen (GUI pixels, after its scissor), or null if it doesn't say. */
		net.minecraft.client.gui.navigation.ScreenRectangle bounds() {
			return state instanceof net.minecraft.client.renderer.state.gui.ScreenArea a ? a.bounds() : null;
		}
	}

	/** The recording in progress, or null. Set while a radar pass draws on a refresh frame. */
	public static List<Op> recording;

	private static final List<List<Op>> PASSES = List.of(new ArrayList<>(), new ArrayList<>());
	/** The whole minimap ("Whole minimap at radar rate"): everything draw() adds, with what draw() returned. */
	private static final List<Op> WHOLE = new ArrayList<>();
	private static int[] wholeResult;
	private static long wholeLast;
	private static long wholeKey = Long.MIN_VALUE;

	/** Whether the radar passes record/replay on their own; off while the whole minimap is being recorded. */
	public static boolean radarPassesOn = true;

	/** Whether the whole minimap redraws this frame (fps 0 = every frame); a key change (place, size, layer, GUI size) redraws at once. */
	public static boolean wholeRefresh(int fps, long key) {
		long now = System.nanoTime();
		if (fps <= 0 || wholeResult == null || key != wholeKey || now - wholeLast >= 1_000_000_000L / fps) {
			wholeLast = now;
			wholeKey = key;
			return true;
		}
		return false;
	}

	/** Draws and records the whole minimap, or replays the last recording; returns what draw() returned. */
	public static int[] whole(boolean fresh, java.util.function.Supplier<int[]> draw) {
		if (fresh || wholeResult == null) {
			WHOLE.clear();
			recording = WHOLE;
			radarPassesOn = false;
			try {
				wholeResult = draw.get();
			} finally {
				recording = null;
				radarPassesOn = true;
			}
			//? if >=26.3
			MinimapTexture.capture(WHOLE);
			return wholeResult;
		}
		//? if >=26.3 {
		if (MinimapTexture.ready() && !WHOLE.isEmpty()) {
			// minimap-texture-1: one picture of the minimap instead of all its pieces
			MinimapTexture.blit(WHOLE.get(0).target());
			return wholeResult;
		}
		//?}
		replay(WHOLE);
		return wholeResult;
	}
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
		WHOLE.clear();
		wholeResult = null;
		//? if >=26.3
		MinimapTexture.forget();
		wholeKey = Long.MIN_VALUE;
	}

	/** Runs radar pass {@code pass} (0 = mobs and items, 1 = players): drawn and recorded when fresh, replayed otherwise. */
	public static void pass(int pass, boolean fresh, Runnable draw) {
		if (!radarPassesOn) {
			// inside a whole-minimap recording: just draw, the outer recording keeps it
			draw.run();
			return;
		}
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
		replay(ops);
	}

	private static void replay(List<Op> ops) {
		for (Op op : ops) apply(op, op.target());
	}

	/** Hands one recorded piece to {@code to}. */
	static void apply(Op op, GuiRenderState to) {
		switch (op.kind()) {
			case ELEMENT -> to.addGuiElement((GuiElementRenderState) op.state());
			case TEXT -> to.addText((GuiTextRenderState) op.state());
			case ITEM -> to.addItem((GuiItemRenderState) op.state());
			case BLIT -> to.addBlitToCurrentLayer((net.minecraft.client.renderer.state.gui.BlitRenderState) op.state());
			case GLYPH -> to.addGlyphToCurrentLayer((GuiElementRenderState) op.state());
			case PIP -> to.addPicturesInPictureState((PictureInPictureRenderState) op.state());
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
