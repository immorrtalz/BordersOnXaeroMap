package com.immorrtalz.bordersonxaeromap.client.components;

import com.immorrtalz.bordersonxaeromap.common.ColorTools;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public class ColorPicker
{
	private final Color[] colors = Color.values();
	private Color selectedColor;
	private int x, y;
	private int height;
	private int colorsGap;

	public ColorPicker(Color selectedColor, int height, int colorsGap)
	{
		this.selectedColor = selectedColor;
		this.height = height;
		this.colorsGap = colorsGap;
	}

	public void setPosition(int x, int y)
	{
		this.x = x;
		this.y = y;
	}

	private int getColorCoordinateX(int index) { return x + index * (height + colorsGap); }

	public Color getHoveredColor(double mouseX, double mouseY)
	{
		if (mouseY < y || mouseY >= y + height) return null;

		for (int i = 0; i < colors.length; i++)
			if (mouseX >= getColorCoordinateX(i) && mouseX < getColorCoordinateX(i) + height)
				return colors[i];

		return null;
	}

	public Color getSelectedColor() { return selectedColor; }

	public boolean click(double mouseX, double mouseY)
	{
		Color hoveredColor = getHoveredColor(mouseX, mouseY);
		if (hoveredColor == null) return false;

		selectedColor = hoveredColor;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		return true;
	}

	public void render(GuiGraphics g, int mouseX, int mouseY)
	{
		Color hoveredColor = getHoveredColor(mouseX, mouseY);

		for (int i = 0; i < colors.length; i++)
		{
			int sx = getColorCoordinateX(i);
			g.fill(sx, y, sx + height, y + height, ColorTools.getColor(colors[i]));

			if (colors[i] == selectedColor) g.renderOutline(sx - 1, y - 1, height + 2, height + 2, 0xFFFFFFFF);
			else if (colors[i] == hoveredColor) g.renderOutline(sx - 1, y - 1, height + 2, height + 2, 0x80FFFFFF);
		}
	}
}