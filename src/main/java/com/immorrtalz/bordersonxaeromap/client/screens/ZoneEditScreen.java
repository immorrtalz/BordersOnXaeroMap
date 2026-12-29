package com.immorrtalz.bordersonxaeromap.client.screens;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

import com.immorrtalz.bordersonxaeromap.ModClient;
import com.immorrtalz.bordersonxaeromap.client.components.ColorPicker;
import com.immorrtalz.bordersonxaeromap.client.components.FlatButton;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.common.ColorTools;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.common.ZonePrivacyType;
import com.immorrtalz.bordersonxaeromap.common.ZoneShapeType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class ZoneEditScreen extends Screen
{
	private static final int PADDING = 8;
	private static final int SECTION_MARGIN = PADDING * 2;
	private static final int SECTION_INNER_GAP = 4;
	private static final int WIDGET_HEIGHT = 20; // Buttons and text fields
	private static final int BUTTONS_GAP = 4;
	private static final int COLOR_PICKER_HEIGHT = 10;
	private static final int COLOR_PICKER_GAP = 2;

	private static final int TEXT_COLOR = 0xFFE6E6E6;
	private static final int BACKGROUND_COLOR = 0x80000000;

	private final Screen parent;
	private final Zone originalZone;
	private final boolean canDelete;
	private final BiConsumer<Zone, Zone> onConfirm;

	// For pending changes
	private EditBox nameTextBox;
	private ZonePrivacyType privacyType;
	private ZoneShapeType shapeType;
	private final ColorPicker borderPicker;
	private final ColorPicker fillPicker;
	private Set<Long> pendingChunkIds;

	private Button privateButton, publicButton, chunksButton, vectorButton, confirmButton;

	private int backgroundX, backgroundY, backgroundW, backgroundH;
	private int titleY, nameLabelY, shapeLabelY, borderLabelY, fillLabelY;

	public ZoneEditScreen(Screen parent, Zone originalZone, boolean canDelete, BiConsumer<Zone, Zone> onConfirm)
	{
		super(Component.translatable("borders_on_xaero_map.edit_zone"));
		this.parent = parent;
		this.originalZone = originalZone;
		this.canDelete = canDelete;
		this.onConfirm = onConfirm;

		this.privacyType = originalZone.getPrivacyType();
		this.shapeType = originalZone.getShapeType();
		this.borderPicker = new ColorPicker(originalZone.getBorderColor(), COLOR_PICKER_HEIGHT, COLOR_PICKER_GAP);
		this.fillPicker = new ColorPicker(originalZone.getFillColor(), COLOR_PICKER_HEIGHT, COLOR_PICKER_GAP);

		this.pendingChunkIds = new HashSet<>(originalZone.getChunkIds());
	}

	@Override
	protected void init()
	{
		int innerWidth = (COLOR_PICKER_HEIGHT + COLOR_PICKER_GAP) * Color.values().length - COLOR_PICKER_GAP;
		int fontLineHeight = font.lineHeight;

		backgroundW = innerWidth + PADDING * 2;

		backgroundH = PADDING * 2 + fontLineHeight + SECTION_MARGIN
			+ (fontLineHeight + SECTION_INNER_GAP + WIDGET_HEIGHT + SECTION_MARGIN) * 3 - fontLineHeight - SECTION_INNER_GAP // Name, privacy, shape sections
			+ (fontLineHeight + SECTION_INNER_GAP + COLOR_PICKER_HEIGHT + SECTION_MARGIN) * 2 // Border, fill sections
			+ (canDelete ? WIDGET_HEIGHT + SECTION_MARGIN : 0) // Delete button
			+ WIDGET_HEIGHT; // Confirm/cancel buttons row

		backgroundX = (width - backgroundW) / 2;
		backgroundY = (height - backgroundH) / 2;

		// Something like a 2D cursor for sequential rendering
		int x = backgroundX + PADDING;
		int y = backgroundY + PADDING;

		// Title
		titleY = y;
		y += fontLineHeight + SECTION_MARGIN;

		// Zone name
		String initialName = nameTextBox != null ? nameTextBox.getValue() : originalZone.getName(); // Needed if the screen is re-initialized (for ex. on window resize, or on returning from drawing mode)
		nameLabelY = y;
		y += fontLineHeight + SECTION_INNER_GAP;

		nameTextBox = new EditBox(font, x, y, innerWidth, WIDGET_HEIGHT, Component.translatable("borders_on_xaero_map.zone_name"));
		nameTextBox.setMaxLength(Zone.NAME_MAX_LENGTH);
		nameTextBox.setResponder(value -> updateConfirmActive());
		nameTextBox.setValue(initialName);
		addRenderableWidget(nameTextBox);
		setInitialFocus(nameTextBox);
		y += WIDGET_HEIGHT + SECTION_MARGIN;

		int buttonsCountInRow = 2;
		int buttonWidth = (innerWidth - BUTTONS_GAP * (buttonsCountInRow - 1)) / buttonsCountInRow;

		// Privacy type
		privateButton = addRenderableWidget(new FlatButton(x, y, buttonWidth, WIDGET_HEIGHT,
			Component.translatable("borders_on_xaero_map.zone_privacy_type.private"), btn -> privacyType = ZonePrivacyType.PRIVATE));

		publicButton = addRenderableWidget(new FlatButton(x + buttonWidth + BUTTONS_GAP, y, buttonWidth, WIDGET_HEIGHT,
			Component.translatable("borders_on_xaero_map.zone_privacy_type.public"), btn ->
		{
			Minecraft.getInstance().setScreen(new DialogScreen(this,
				Component.translatable("borders_on_xaero_map.make_zone_public"),
				Component.translatable("borders_on_xaero_map.make_zone_public_question")
					.append(" ")
					.append(Component.translatable("borders_on_xaero_map.this_action_cannot_be_undone")),
				confirmed ->
				{
					if (confirmed)
					{
						privacyType = ZonePrivacyType.PUBLIC;
						onClose();
					}
				}));
		}));

		privateButton.active = originalZone.getPrivacyType() != ZonePrivacyType.PUBLIC;

		y += WIDGET_HEIGHT + SECTION_MARGIN;

		// Shape type
		shapeLabelY = y;
		y += fontLineHeight + SECTION_INNER_GAP;

		chunksButton = addRenderableWidget(new FlatButton(x, y, buttonWidth, WIDGET_HEIGHT,
			Component.translatable("borders_on_xaero_map.zone_shape_type.chunks"), btn -> {}));

		vectorButton = addRenderableWidget(new FlatButton(x + buttonWidth + BUTTONS_GAP, y, buttonWidth, WIDGET_HEIGHT,
			Component.translatable("borders_on_xaero_map.zone_shape_type.vector"), btn -> {}));

		chunksButton.active = false;
		vectorButton.active = false;

		y += WIDGET_HEIGHT + SECTION_MARGIN;

		// Border color
		borderLabelY = y;
		y += fontLineHeight + SECTION_INNER_GAP;
		borderPicker.setPosition(x, y);
		y += COLOR_PICKER_HEIGHT + SECTION_MARGIN;

		// Fill color
		fillLabelY = y;
		y += fontLineHeight + SECTION_INNER_GAP;
		fillPicker.setPosition(x, y);
		y += COLOR_PICKER_HEIGHT + SECTION_MARGIN;

		// Delete button
		if (canDelete)
		{
			addRenderableWidget(new FlatButton(x, y, innerWidth, WIDGET_HEIGHT, 0xFFE60A0A,
				Component.translatable("borders_on_xaero_map.delete_zone"), btn -> delete()));

			y += WIDGET_HEIGHT + SECTION_MARGIN;
		}

		// Cancel / Confirm buttons
		addRenderableWidget(new FlatButton(x, y, buttonWidth, WIDGET_HEIGHT, CommonComponents.GUI_CANCEL, btn -> onClose()));

		confirmButton = addRenderableWidget(new FlatButton(x + buttonWidth + BUTTONS_GAP, y, buttonWidth, WIDGET_HEIGHT,
			Component.translatable("borders_on_xaero_map.confirm"), btn -> confirm()));

		updateConfirmActive();
	}

	private Zone buildPendingZone()
	{
		Zone pendingZone = new Zone(originalZone.getId(), originalZone.getDimension(), nameTextBox.getValue().trim(), originalZone.getOwnerUuid(),
			shapeType, privacyType, borderPicker.getSelectedColor(), fillPicker.getSelectedColor(), new HashSet<>(pendingChunkIds));

		return pendingZone;
	}

	private void confirm()
	{
		Zone editedZone = buildPendingZone();
		onConfirm.accept(originalZone, editedZone);
		onClose();
	}

	private void delete()
	{
		Minecraft.getInstance().setScreen(new DialogScreen(this,
			Component.translatable("borders_on_xaero_map.delete_zone"),
			Component.translatable("borders_on_xaero_map.delete_zone_question")
				.append(" ")
				.append(Component.translatable("borders_on_xaero_map.this_action_cannot_be_undone")),
			confirmed ->
			{
				if (confirmed)
				{
					ModClient.deleteZone(originalZone.getId());
					onClose();
				}
			}));
	}

	private void updateConfirmActive()
	{
		if (confirmButton != null)
			confirmButton.active = nameTextBox != null && !nameTextBox.getValue().isBlank() && Zone.isValidName(nameTextBox.getValue().trim());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		super.render(g, mouseX, mouseY, partialTick);

		int x = backgroundX + PADDING;

		g.drawCenteredString(font, title, backgroundX + backgroundW / 2, titleY, 0xFFFFFFFF);
		g.drawString(font, Component.translatable("borders_on_xaero_map.zone_name"), x, nameLabelY, TEXT_COLOR, false);
		g.drawString(font, Component.translatable("borders_on_xaero_map.zone_shape_type"), x, shapeLabelY, TEXT_COLOR, false);
		g.drawString(font, Component.translatable("borders_on_xaero_map.border_color"), x, borderLabelY, TEXT_COLOR, false);
		g.drawString(font, Component.translatable("borders_on_xaero_map.fill_color"), x, fillLabelY, TEXT_COLOR, false);

		// Highlight selected option
		Button	privacyButton = privacyType == ZonePrivacyType.PRIVATE ? privateButton : publicButton,
					shapeButton = shapeType == ZoneShapeType.CHUNKS ? chunksButton : vectorButton;

		g.renderOutline(privacyButton.getX(), privacyButton.getY(), privacyButton.getWidth(), privacyButton.getHeight(), 0xBFFFFFFF);
		g.renderOutline(shapeButton.getX(), shapeButton.getY(), shapeButton.getWidth(), shapeButton.getHeight(), 0xBFFFFFFF);

		borderPicker.render(g, mouseX, mouseY);
		fillPicker.render(g, mouseX, mouseY);

		// Hovered color name tooltip
		Color hoveredColor = borderPicker.getHoveredColor(mouseX, mouseY);
		if (hoveredColor == null) hoveredColor = fillPicker.getHoveredColor(mouseX, mouseY);

		if (hoveredColor != null) g.renderTooltip(font, ColorTools.getColorName(hoveredColor), mouseX, mouseY);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		super.renderBackground(g, mouseX, mouseY, partialTick);
		g.fill(backgroundX, backgroundY, backgroundX + backgroundW, backgroundY + backgroundH, BACKGROUND_COLOR);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (button == 0 && (borderPicker.click(mouseX, mouseY) || fillPicker.click(mouseX, mouseY))) return true;
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void onClose() { minecraft.setScreen(parent); }
}