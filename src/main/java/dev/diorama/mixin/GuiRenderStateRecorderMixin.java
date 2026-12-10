//? if >=1.21.6 {
package dev.diorama.mixin;

import dev.diorama.render.RadarCache;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quasar MC: lets {@link RadarCache} record what the minimap's radar adds to the GUI, to hand it in again on later frames. */
@Mixin(GuiRenderState.class)
public abstract class GuiRenderStateRecorderMixin {
	@Inject(method = "addGuiElement", at = @At("HEAD"))
	private void diorama$recordElement(GuiElementRenderState state, CallbackInfo ci) {
		if (RadarCache.recording != null) RadarCache.element((GuiRenderState) (Object) this, state);
	}

	@Inject(method = "addText", at = @At("HEAD"))
	private void diorama$recordText(GuiTextRenderState state, CallbackInfo ci) {
		if (RadarCache.recording != null) RadarCache.text((GuiRenderState) (Object) this, state);
	}

	@Inject(method = "addItem", at = @At("HEAD"))
	private void diorama$recordItem(GuiItemRenderState state, CallbackInfo ci) {
		if (RadarCache.recording != null) RadarCache.item((GuiRenderState) (Object) this, state);
	}

	@Inject(method = "addBlitToCurrentLayer", at = @At("HEAD"))
	private void diorama$recordBlit(BlitRenderState state, CallbackInfo ci) {
		if (RadarCache.recording != null) RadarCache.blit((GuiRenderState) (Object) this, state);
	}

	@Inject(method = "addGlyphToCurrentLayer", at = @At("HEAD"))
	private void diorama$recordGlyph(GuiElementRenderState state, CallbackInfo ci) {
		if (RadarCache.recording != null) RadarCache.glyph((GuiRenderState) (Object) this, state);
	}

	@Inject(method = "addPicturesInPictureState", at = @At("HEAD"))
	private void diorama$recordPip(PictureInPictureRenderState state, CallbackInfo ci) {
		if (RadarCache.recording != null) RadarCache.pip((GuiRenderState) (Object) this, state);
	}
}
//?}
