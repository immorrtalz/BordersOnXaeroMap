package com.immorrtalz.bordersonxaeromap.client;

import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.glfw.GLFW;

import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMapClient;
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
	public static Long getSelectedZoneId() { return selectedZoneId; }

	public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event)
	{
		int eventButton = event.getButton();

		if (!(event.getScreen() instanceof GuiMap mapScreen) || !BordersOnXaeroMapClient.isAllZonesVisible() || (eventButton != LMB && eventButton != RMB) || GuiMap.hiddenUI)
			return;

		double	mouseX = event.getMouseX(),
					mouseY = event.getMouseY();

		if (BordersOnXaeroMapClient.isInDrawingMode())
		{
			if (isInDrawingClick) onMouseReleased(event.getScreen(), eventButton);
			else handleDrawingModeMousePressed(event, mapScreen, mouseX, mouseY);
			return;
		}

		// Clicked a button or something else, not the map
		if (mapScreen.getChildAt(mouseX, mouseY).isPresent()) return;

		Zone zoneUnderMouse = ZoneMapRenderer.getZoneAtPoint(mouseX, mouseY);
		long nowClickTime = Util.getMillis();

		if (zoneUnderMouse != null)
		{
			final boolean isDoubleClick = zoneUnderMouse.getId() == lastClickedZoneId && nowClickTime - lastClickTime <= DOUBLE_CLICK_INTERVAL;

			if (isDoubleClick && isZoneOwner(zoneUnderMouse))
			{
				lastClickedZoneId = Long.MIN_VALUE;
				event.setCanceled(true); // Xaero shouldn't handle the second click
				Minecraft.getInstance().setScreen(new ZoneEditScreen(mapScreen, zoneUnderMouse, true, BordersOnXaeroMapClient::applyZoneEdit));
				return;
			}
		}

		lastClickTime = nowClickTime;
		lastClickedZoneId = zoneUnderMouse != null ? zoneUnderMouse.getId() : Long.MIN_VALUE;
	}

	public static void onMouseDragged(ScreenEvent.MouseDragged.Pre event)
	{
		int eventButton = event.getMouseButton();

		if (!BordersOnXaeroMapClient.isInDrawingMode() || !(event.getScreen() instanceof GuiMap) || (eventButton != LMB && eventButton != RMB) || GuiMap.hiddenUI)
			return;

		event.setCanceled(true);
		handleChunk(event.getMouseX(), event.getMouseY(), eventButton, true);
	}

	public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) { onMouseReleased(event.getScreen(), event.getButton()); }

	private static void onMouseReleased(Screen screen, int button)
	{
		if (!BordersOnXaeroMapClient.isInDrawingMode() || !(screen instanceof GuiMap) || (button != LMB && button != RMB) || GuiMap.hiddenUI)
			return;

		@Nullable Zone newZoneBeingDrawn = BordersOnXaeroMapClient.getNewZoneBeingDrawn();

		if (newZoneBeingDrawn == null) BordersOnXaeroMapClient.applyPendingChunkUpdates();
		else BordersOnXaeroMapClient.createZone(newZoneBeingDrawn);

		isInDrawingClick = false;
	}

	/* public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event)
	{
		if (!(event.getScreen() instanceof GuiMap) || !BordersOnXaeroMapClient.isInDrawingMode()) return;
		event.setCanceled(true);
	} */

	private static void handleDrawingModeMousePressed(ScreenEvent.MouseButtonPressed.Pre event, GuiMap mapScreen, double mouseX, double mouseY)
	{
		if (mapScreen.getChildAt(mouseX, mouseY).isPresent())
		{
			BordersOnXaeroMapClient.setInDrawingMode(false);
			return;
		}

		int eventButton = event.getButton();
		if (eventButton != LMB && eventButton != RMB) return;

		event.setCanceled(true);
		handleChunk(mouseX, mouseY, eventButton, false);
	}

	public static void handleChunk(double mouseX, double mouseY, int eventButton, boolean isDragging)
	{
		final @Nullable Zone zoneUnderMouse = ZoneMapRenderer.getZoneAtPoint(mouseX, mouseY);
		if (zoneUnderMouse != null && !isZoneOwner(zoneUnderMouse)) return;

		if (!isDragging)
			selectedZoneId = eventButton == LMB && zoneUnderMouse != null && isZoneOwner(zoneUnderMouse) ? zoneUnderMouse.getId() : null;

		final Zone selectedZone = BordersOnXaeroMapClient.getZoneById(selectedZoneId).orElse(null);

		final ChunkPos chunkUnderMouse = ZoneMapRenderer.guiToChunk(mouseX, mouseY);
		final long chunkUnderMouseId = ChunkPos.asLong(chunkUnderMouse.x, chunkUnderMouse.z);
		final boolean isChunkAlreadyPending = BordersOnXaeroMapClient.getPendingChunkUpdates().stream().anyMatch(c -> c.chunkId == chunkUnderMouseId);
		final Long zoneUnderMouseId = zoneUnderMouse == null ? null : zoneUnderMouse.getId();

		if (eventButton == LMB)
		{
			if (selectedZone == null && zoneUnderMouse == null && !isDragging)
			{
				Color randomColor = ColorTools.getRandomColor();

				Zone zone = new Zone(
					BordersOnXaeroMapClient.nextTempZoneId(),
					Minecraft.getInstance().level.dimension().location().toString(),
					Component.translatable("borders_on_xaero_map.new_zone").getString(),
					BordersOnXaeroMapClient.getPlayerUuid(),
					ZoneShapeType.CHUNKS,
					ZonePrivacyType.PRIVATE,
					randomColor,
					randomColor,
					Set.of(chunkUnderMouseId));

				BordersOnXaeroMapClient.setNewZoneBeingDrawn(zone);
				selectedZoneId = zone.getId();
			}
			else if (selectedZone != null && !selectedZone.hasChunkId(chunkUnderMouseId) && !isChunkAlreadyPending)
			{
				Zone newZoneBeingDrawn = BordersOnXaeroMapClient.getNewZoneBeingDrawn();

				if (newZoneBeingDrawn == null)
					BordersOnXaeroMapClient.addPendingChunk(chunkUnderMouseId, zoneUnderMouseId, newZoneBeingDrawn == null ? selectedZone.getId() : newZoneBeingDrawn.getId());
				else BordersOnXaeroMapClient.setNewZoneBeingDrawn(newZoneBeingDrawn.addChunkId(chunkUnderMouseId));
			}
		}
		else if (zoneUnderMouse != null && !isChunkAlreadyPending)
			BordersOnXaeroMapClient.addPendingChunk(chunkUnderMouseId, zoneUnderMouseId, null);
	}

	private static boolean isZoneOwner(@NonNull Zone zone)
	{
		final UUID playerUuid = BordersOnXaeroMapClient.getPlayerUuid();
		return playerUuid.equals(zone.getOwnerUuid());
	}
}