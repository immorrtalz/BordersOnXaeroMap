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
			if (!isInDrawingClick) bordersonxaeromap$handleDrawingModeMousePressed(event, mapScreen, mouseX, mouseY);
			return;
		}

		// Clicked a button or something else, not the map
		if (mapScreen.getChildAt(mouseX, mouseY).isPresent()) return;

		Zone clickedZone = ZoneMapRenderer.getZoneAtPoint(mouseX, mouseY);
		long nowClickTime = Util.getMillis();

		if (clickedZone != null)
		{
			final boolean isDoubleClick = clickedZone.getId() == lastClickedZoneId && nowClickTime - lastClickTime <= DOUBLE_CLICK_INTERVAL;

			if (isDoubleClick && isZoneOwner(clickedZone))
			{
				lastClickedZoneId = Long.MIN_VALUE;
				event.setCanceled(true); // Xaero shouldn't handle the second click
				Minecraft.getInstance().setScreen(new ZoneEditScreen(mapScreen, clickedZone, true, BordersOnXaeroMapClient::applyZoneEdit));
				return;
			}
		}

		lastClickTime = nowClickTime;
		lastClickedZoneId = clickedZone != null ? clickedZone.getId() : Long.MIN_VALUE;
	}

	private static void bordersonxaeromap$handleDrawingModeMousePressed(ScreenEvent.MouseButtonPressed.Pre event, GuiMap mapScreen, double mouseX, double mouseY)
	{
		if (mapScreen.getChildAt(mouseX, mouseY).isPresent())
		{
			BordersOnXaeroMapClient.setInDrawingMode(false);
			return;
		}

		int eventButton = event.getButton();
		if (eventButton != LMB && eventButton != RMB) return;

		event.setCanceled(true);

		final @Nullable Zone clickedZone = ZoneMapRenderer.getZoneAtPoint(mouseX, mouseY);
		selectedZoneId = clickedZone != null && isZoneOwner(clickedZone) ? clickedZone.getId() : null;
		handleChunk(mouseX, mouseY, eventButton, true);
	}

	public static void onMouseDragged(ScreenEvent.MouseDragged.Pre event)
	{
		int eventButton = event.getMouseButton();

		if (!BordersOnXaeroMapClient.isInDrawingMode() || !(event.getScreen() instanceof GuiMap) || (eventButton != LMB && eventButton != RMB) || GuiMap.hiddenUI)
			return;

		event.setCanceled(true);
		handleChunk(event.getMouseX(), event.getMouseY(), eventButton, false);
	}

	public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event)
	{
		if (!BordersOnXaeroMapClient.isInDrawingMode() || !(event.getScreen() instanceof GuiMap) || (event.getButton() != LMB && event.getButton() != RMB) || GuiMap.hiddenUI)
			return;

		event.setCanceled(true);
		BordersOnXaeroMapClient.applyPendingChunkUpdates();
		isInDrawingClick = false;
	}

	public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event)
	{
		if (!(event.getScreen() instanceof GuiMap) || !BordersOnXaeroMapClient.isInDrawingMode()) return;
		event.setCanceled(true);
	}

	public static void handleChunk(double mouseX, double mouseY, int eventButton, boolean fromPressMouseButton)
	{
		final @Nullable Zone clickedZone = ZoneMapRenderer.getZoneAtPoint(mouseX, mouseY);
		if (clickedZone != null && !isZoneOwner(clickedZone)) return;

		final Zone selectedZone = selectedZoneId == null ? null : BordersOnXaeroMapClient.getAllZones().stream().filter(z -> z.getId() == selectedZoneId).findFirst().orElse(null);

		final ChunkPos chunk = ZoneMapRenderer.guiToChunk(mouseX, mouseY);
		final long chunkId = ChunkPos.asLong(chunk.x, chunk.z);
		final boolean isChunkAlreadyPending = BordersOnXaeroMapClient.getPendingChunkUpdates().stream().anyMatch(c -> c.chunkId == chunkId);
		final Long oldZoneId = clickedZone == null ? null : clickedZone.getId();

		if (eventButton == LMB)
		{
			if (selectedZone == null && clickedZone == null && fromPressMouseButton)
			{
				BordersOnXaeroMapClient.isCreatingNewZone = true;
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
					Set.of(chunkId));

				BordersOnXaeroMapClient.createZone(zone, false);

				selectedZoneId = zone.getId();
			}
			else if (selectedZone != null && !selectedZone.hasChunkId(chunkId) && !isChunkAlreadyPending)
				BordersOnXaeroMapClient.addPendingChunk(chunkId, oldZoneId, selectedZone.getId());
		}
		else if (clickedZone != null && !isChunkAlreadyPending)
			BordersOnXaeroMapClient.addPendingChunk(chunkId, oldZoneId, null);
	}

	public static void handleChunk(double mouseX, double mouseY, int eventButton)
	{
		handleChunk(mouseX, mouseY, eventButton, false);
	}

	private static boolean isZoneOwner(@NonNull Zone zone)
	{
		final UUID playerUuid = BordersOnXaeroMapClient.getPlayerUuid();
		return playerUuid.equals(zone.getOwnerUuid());
	}
}