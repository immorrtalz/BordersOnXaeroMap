package com.immorrtalz.bordersonxaeromap.client.screens;

import java.util.List;
import java.util.function.Consumer;

import com.immorrtalz.bordersonxaeromap.client.components.FlatButton;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class DialogScreen extends Screen
{
	private static final int PADDING = 8;
	private static final int SECTION_MARGIN = PADDING * 2;
	private static final int WIDGET_HEIGHT = 20;
	private static final int BUTTONS_GAP = 4;

	private static final int TEXT_COLOR = 0xFFE6E6E6;
	private static final int BACKGROUND_COLOR = 0x80000000;

	private final Screen parent;
	private final Component translatedText;
	private final Consumer<Boolean> onConfirm;
	private final Component cancelTitle;
	private final Component confirmTitle;

	private List<FormattedCharSequence> titleLines;
	private List<FormattedCharSequence> textLines;

	private final int innerWidth = 256;
	private int backgroundX, backgroundY, backgroundW, backgroundH;
	private int titleY, textY;

	/** cancelTitle/confirmTitle: set to `null` to keep default Cancel/Confirm texts */
	public DialogScreen(Screen parent, Component title, Component translatedText, Component cancelTitle, Component confirmTitle, Consumer<Boolean> onConfirm)
	{
		super(title);
		this.parent = parent;
		this.translatedText = translatedText;
		this.onConfirm = onConfirm;
		this.cancelTitle = cancelTitle != null ? cancelTitle : CommonComponents.GUI_CANCEL;
		this.confirmTitle = confirmTitle != null ? confirmTitle : Component.translatable("borders_on_xaero_map.confirm");
	}

	public DialogScreen(Screen parent, Component title, Component translatedText, Consumer<Boolean> onConfirm)
	{
		this(parent, title, translatedText, null, null, onConfirm);
	}

	@Override
	protected void init()
	{
		int fontLineHeight = font.lineHeight;

		titleLines = font.split(title, innerWidth);
		textLines = font.split(translatedText, innerWidth);

		int titleHeight = titleLines.size() * fontLineHeight;
		int textHeight = textLines.size() * fontLineHeight;

		backgroundW = innerWidth + PADDING * 2;
		backgroundH = PADDING * 2 + titleHeight + textHeight + SECTION_MARGIN * 2 + WIDGET_HEIGHT;

		backgroundX = (width - backgroundW) / 2;
		backgroundY = (height - backgroundH) / 2;

		int x = backgroundX + PADDING;
		int y = backgroundY + PADDING;

		// Title
		titleY = y;
		y += titleHeight + SECTION_MARGIN;

		// Text
		textY = y;
		y += textHeight + SECTION_MARGIN;

		final int buttonWidth = (innerWidth - BUTTONS_GAP) / 2;

		addRenderableWidget(new FlatButton(x, y, buttonWidth, WIDGET_HEIGHT, cancelTitle, btn -> cancel()));

		addRenderableWidget(new FlatButton(x + buttonWidth + BUTTONS_GAP, y, buttonWidth, WIDGET_HEIGHT, confirmTitle, btn -> confirm()));
	}

	private void cancel()
	{
		onClose();
		onConfirm.accept(false);
	}

	private void confirm()
	{
		onClose();
		onConfirm.accept(true);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		super.render(g, mouseX, mouseY, partialTick);

		int centerX = backgroundX + backgroundW / 2;
		int fontLineHeight = font.lineHeight;

		for (int i = 0; i < titleLines.size(); i++)
			g.drawCenteredString(font, titleLines.get(i), centerX, titleY + i * fontLineHeight, 0xFFFFFFFF);

		for (int i = 0; i < textLines.size(); i++)
			g.drawCenteredString(font, textLines.get(i), centerX, textY + i * fontLineHeight, TEXT_COLOR);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		super.renderBackground(g, mouseX, mouseY, partialTick);
		g.fill(backgroundX, backgroundY, backgroundX + backgroundW, backgroundY + backgroundH, BACKGROUND_COLOR);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) { return super.mouseClicked(mouseX, mouseY, button); }

	@Override
	public void onClose() { minecraft.setScreen(parent); }
}