package com.immorrtalz.bordersonxaeromap.client.components;

import com.immorrtalz.bordersonxaeromap.common.ColorTools;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class FlatButton extends Button
{
	private static final int BG_NORMAL_COMPOSITE_ALPHA = (int)(255 * 0.3);
	private static final int BG_HOVERED_COMPOSITE_ALPHA = (int)(255 * 0.55);
	private static final int BG_DISABLED_COMPOSITE_ALPHA = (int)(255 * 0.15);

	private static final int FG_DISABLED_ALPHA = (int)(255 * 0.5);

	private int BG_NORMAL, BG_HOVERED, BG_DISABLED, FG_NORMAL = 0xFFFFFFFF, FG_DISABLED;

	public FlatButton(int x, int y, int width, int height, int baseColor, Component message, OnPress onPress)
	{
		super(x, y, width, height, message, onPress, DEFAULT_NARRATION);

		BG_NORMAL = ColorTools.blendOver(ColorTools.withAlpha(0xFF000000, BG_NORMAL_COMPOSITE_ALPHA),
			ColorTools.withAlpha(baseColor, (int)(BG_NORMAL_COMPOSITE_ALPHA * 1.5)));

		BG_HOVERED = ColorTools.blendOver(ColorTools.withAlpha(0xFF000000, BG_HOVERED_COMPOSITE_ALPHA),
			ColorTools.withAlpha(baseColor, BG_HOVERED_COMPOSITE_ALPHA));

		BG_DISABLED = ColorTools.blendOver(ColorTools.withAlpha(0xFF000000, BG_DISABLED_COMPOSITE_ALPHA),
			ColorTools.withAlpha(baseColor, BG_DISABLED_COMPOSITE_ALPHA));

		FG_DISABLED = ColorTools.withAlpha(FG_NORMAL, FG_DISABLED_ALPHA);
	}

	public FlatButton(int x, int y, int width, int height, Color baseColor, Component message, OnPress onPress)
		{ this(x, y, width, height, ColorTools.getColor(baseColor), message, onPress); }

	public FlatButton(int x, int y, int width, int height, Component message, OnPress onPress)
		{ this(x, y, width, height, 0xFF000000, message, onPress); }

	@Override
	public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		int bg = active ? isHoveredOrFocused() ? BG_HOVERED : BG_NORMAL : BG_DISABLED;

		g.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);
		g.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, active ? FG_NORMAL : FG_DISABLED);
	}
}