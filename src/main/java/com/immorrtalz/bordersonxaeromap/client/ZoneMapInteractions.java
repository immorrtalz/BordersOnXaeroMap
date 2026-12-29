package com.immorrtalz.bordersonxaeromap.client;

import java.util.Optional;
import java.util.Set;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.immorrtalz.bordersonxaeromap.ModClient;
import com.immorrtalz.bordersonxaeromap.client.screens.ZoneEditScreen;
import com.immorrtalz.bordersonxaeromap.common.ColorTools;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.common.ZonePrivacyType;
import com.immorrtalz.bordersonxaeromap.common.ZoneShapeType;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.client.event.ScreenEvent;
import xaero.map.gui.GuiMap;

public class ZoneMapInteractions
{
	private static final long DOUBLE_CLICK_INTERVAL = 300;
	private static final int LMB = GLFW.GLFW_MOUSE_BUTTON_1;
	private static final int RMB = GLFW.GLFW_MOUSE_BUTTON_2;

	private static long lastClickTime;
	private static long lastClickedZoneId = 0;
	private static boolean isInDrawingClick = false;

	private static @Nullable Long selectedZoneId = null;
	public static Optional<Long> getSelectedZoneId() { return Optional.ofNullable(selectedZoneId); }

	public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event)
	{
		final int eventButton = event.getButton();

		if (!(event.getScreen() instanceof GuiMap mapScreen) || !ModClient.isAllZonesVisible()
			|| (eventButton != LMB && eventButton != RMB) || GuiMap.hiddenUI)
			return;

		final double	mouseX = event.getMouseX(),
							mouseY = event.getMouseY();

		// Clicked a button or something else, not the map
		if (mapScreen.getChildAt(mouseX, mouseY).isPresent())
		{
			if (ModClient.isInDrawingMode())
			{
				ModClient.setInDrawingMode(false);
				isInDrawingClick = false;
				selectedZoneId = null;
			}

			return;
		}

		if (ModClient.isInDrawingMode())
		{
			if (isInDrawingClick) onMouseReleased(event.getScreen(), eventButton);
			else
			{
				if (eventButton != LMB && eventButton != RMB) return;

				event.setCanceled(true);
				handleChunk(mouseX, mouseY, eventButton, false);
			}

			return;
		}

		if (eventButton != LMB) return;

		final Zone zoneUnderMouse = ZoneMapRenderer.getZoneAtPoint(mouseX, mouseY);
		final long nowClickTime = Util.getMillis();

		if (zoneUnderMouse != null)
		{
			final boolean isDoubleClick = zoneUnderMouse.getId() == lastClickedZoneId && nowClickTime - lastClickTime <= DOUBLE_CLICK_INTERVAL;

			if (isDoubleClick && zoneUnderMouse.isOwner())
			{
				lastClickedZoneId = Long.MIN_VALUE;
				event.setCanceled(true); // Xaero shouldn't handle the second click
				Minecraft.getInstance().setScreen(new ZoneEditScreen(mapScreen, zoneUnderMouse, true, ModClient::applyZoneEdit));
				return;
			}
		}

		lastClickTime = nowClickTime;
		lastClickedZoneId = zoneUnderMouse != null ? zoneUnderMouse.getId() : Long.MIN_VALUE;
	}

	public static void onMouseDragged(ScreenEvent.MouseDragged.Pre event)
	{
		int eventButton = event.getMouseButton();

		if (!ModClient.isInDrawingMode() || !(event.getScreen() instanceof GuiMap) || (eventButton != LMB && eventButton != RMB) || GuiMap.hiddenUI)
			return;

		event.setCanceled(true);
		handleChunk(event.getMouseX(), event.getMouseY(), eventButton, true);
	}

	public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) { onMouseReleased(event.getScreen(), event.getButton()); }

	private static void onMouseReleased(Screen screen, int button)
	{
		if (!ModClient.isInDrawingMode() || !(screen instanceof GuiMap) || (button != LMB && button != RMB) || GuiMap.hiddenUI)
			return;

		ModClient.getNewZoneBeingDrawn().ifPresentOrElse(newZoneBeingDrawn -> ModClient.createZone(newZoneBeingDrawn),
			() -> ModClient.applyPendingChunkUpdates());

		isInDrawingClick = false;
		selectedZoneId = null;
	}

	/* public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event)
	{
		if (!(event.getScreen() instanceof GuiMap) || !BordersOnXaeroMapClient.isInDrawingMode()) return;
		event.setCanceled(true);
	} */

	public static void handleChunk(double mouseX, double mouseY, int eventButton, boolean isDragging)
	{
		final @Nullable Zone zoneUnderMouse = ZoneMapRenderer.getZoneAtPoint(mouseX, mouseY);
		if (zoneUnderMouse != null && !zoneUnderMouse.isOwner()) return;

		if (!isDragging)
			selectedZoneId = eventButton == LMB && zoneUnderMouse != null && zoneUnderMouse.isOwner() ? zoneUnderMouse.getId() : null;

		final Zone selectedZone = selectedZoneId == null ? null : ModClient.getZoneById(selectedZoneId).orElse(null);

		final ChunkPos chunkUnderMouse = ZoneMapRenderer.guiToChunk(mouseX, mouseY);
		final long chunkUnderMouseId = ChunkPos.asLong(chunkUnderMouse.x, chunkUnderMouse.z);
		final boolean isChunkAlreadyPending = ModClient.getPendingChunkUpdates().stream().anyMatch(c -> c.chunkId == chunkUnderMouseId);
		final Long zoneUnderMouseId = zoneUnderMouse == null ? null : zoneUnderMouse.getId();

		if (eventButton == LMB)
		{
			if (selectedZone == null && zoneUnderMouse == null && !isDragging)
			{
				Color randomColor = ColorTools.getRandomColor();

				Zone zone = new Zone(
					ModClient.nextTempZoneId(),
					Minecraft.getInstance().level.dimension().location().toString(),
					Component.translatable("borders_on_xaero_map.new_zone").getString(),
					ModClient.getPlayerUuid(),
					ZoneShapeType.CHUNKS,
					ZonePrivacyType.PRIVATE,
					randomColor,
					randomColor,
					Set.of(chunkUnderMouseId));

				ModClient.setNewZoneBeingDrawn(zone);
				selectedZoneId = zone.getId();
			}
			else if (selectedZone != null && !selectedZone.hasChunkId(chunkUnderMouseId) && !isChunkAlreadyPending)
			{
				ModClient.getNewZoneBeingDrawn().ifPresentOrElse(newZoneBeingDrawn -> ModClient.setNewZoneBeingDrawn(newZoneBeingDrawn.addChunkId(chunkUnderMouseId)),
					() -> ModClient.addPendingChunk(chunkUnderMouseId, zoneUnderMouseId, selectedZone.getId()));
			}
		}
		else if (zoneUnderMouse != null && !isChunkAlreadyPending)
			ModClient.addPendingChunk(chunkUnderMouseId, zoneUnderMouseId, null);
	}
}