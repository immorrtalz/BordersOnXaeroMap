package com.immorrtalz.bordersonxaeromap.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMapClient;
import com.immorrtalz.bordersonxaeromap.client.ZoneMapRenderer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import xaero.lib.client.gui.widget.Tooltip;
import xaero.map.MapProcessor;
import xaero.map.gui.GuiMap;
import xaero.map.gui.GuiTexturedButton;
import xaero.map.world.MapDimension;

@Mixin(value = GuiMap.class, remap = false)
public abstract class GuiMapMixin extends Screen
{
	@Shadow private double cameraX;
	@Shadow private double cameraZ;
	@Shadow private double scale;
	@Shadow private MapProcessor mapProcessor;
	@Shadow public boolean shouldReinit;

	private static final int TOOLBAR_START_Y = 40;
	private static final int TOOLBAR_BUTTON_W = 20;
	private static final int TOOLBAR_BUTTON_H = 20;
	private static final int TOOLBAR_BUTTON_TEXTURE_W = 16;
	private static final int TOOLBAR_BUTTON_TEXTURE_H = 16;

	protected GuiMapMixin(Component title) { super(title); }

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lxaero/map/element/MapElementRenderHandler;render"))
	private void bordersonxaeromap$renderZones(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci)
	{
		MapDimension mapDim = mapProcessor.getMapWorld().getCurrentDimension();
		if (mapDim == null) return;

		ZoneMapRenderer.render(graphics, cameraX, cameraZ, scale, mapDim.getDimId().location().toString());
		ZoneMapRenderer.renderDrawingOverlay(graphics, cameraX, cameraZ, scale, mouseX, mouseY);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void bordersonxaeromap$addButtons(CallbackInfo ci)
	{
		boolean isAllZonesVisible = BordersOnXaeroMapClient.isAllZonesVisible();
		boolean isInDrawingMode = BordersOnXaeroMapClient.isInDrawingMode();

		Tooltip toggleAllZonesTooltip = new Tooltip(Component.translatable("borders_on_xaero_map.toolbar_button.zones_visibility_" + (isAllZonesVisible ? "on" : "off")));
		Tooltip toggleDrawingModeTooltip = new Tooltip(Component.translatable("borders_on_xaero_map.toolbar_button.draw_mode_" + (isInDrawingMode ? "on" : "off")));

		addRenderableWidget(new GuiTexturedButton(this.width - TOOLBAR_BUTTON_W, TOOLBAR_START_Y,
			TOOLBAR_BUTTON_W, TOOLBAR_BUTTON_H,
			0, isInDrawingMode ? 32 : isAllZonesVisible ? 0 : 16,
			TOOLBAR_BUTTON_TEXTURE_W, TOOLBAR_BUTTON_TEXTURE_H,
			BordersOnXaeroMapClient.GUI_TEXTURE,
			btn ->
			{
				BordersOnXaeroMapClient.setAllZonesVisible(!isAllZonesVisible);
				shouldReinit = true; // For swapping icon/tooltip
				btn.active = !isInDrawingMode;
			},
			() -> toggleAllZonesTooltip));

		addRenderableWidget(new GuiTexturedButton(this.width - TOOLBAR_BUTTON_W, TOOLBAR_START_Y + TOOLBAR_BUTTON_H,
			TOOLBAR_BUTTON_W, TOOLBAR_BUTTON_H,
			16, isInDrawingMode ? 0 : 16,
			TOOLBAR_BUTTON_TEXTURE_W, TOOLBAR_BUTTON_TEXTURE_H,
			BordersOnXaeroMapClient.GUI_TEXTURE,
			btn ->
			{
				if (isInDrawingMode) bordersonxaeromap$exitDrawingMode();
				else BordersOnXaeroMapClient.setAllZonesVisible(true);

				BordersOnXaeroMapClient.setInDrawingMode(!isInDrawingMode);
				shouldReinit = true; // For swapping icon/tooltip
			},
			() -> toggleDrawingModeTooltip));
	}

	private void bordersonxaeromap$exitDrawingMode()
	{
		BordersOnXaeroMapClient.setInDrawingMode(false);
		BordersOnXaeroMapClient.discardPendingChunks();
	}
}