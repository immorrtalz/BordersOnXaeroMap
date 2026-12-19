/* This file contains AI-generated content */

package com.immorrtalz.bordersonxaeromap.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.joml.Matrix4f;
import org.joml.Vector2i;

import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMapClient;
import com.immorrtalz.bordersonxaeromap.common.ColorTools;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.ColorPurpose;
import com.immorrtalz.bordersonxaeromap.common.PendingChunkUpdate;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.common.ZoneShapeType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

public class ZoneMapRenderer
{
	private static class ZoneCache
	{
		ZoneShapeType shapeType;
		long[] idsOrPoints;
		byte[] masks;
		List<ZonePart> parts;
	}

	private static class ZonePart { int minX, maxX, minZ, maxZ, labelX, labelZ; }

	private record ZoneRenderData(Zone zone, ZoneCache cache, int borderColor, int fillColor, int labelColor) {}

	private static final int MIN_LABEL_HEIGHT = 8;

	// For borders masking
	private static final int TOP = 1, BOTTOM = 2, LEFT = 4, RIGHT = 8;
	private static final Map<Zone, ZoneCache> CACHE = new WeakHashMap<>();

	private static double lastCamX, lastCamZ, lastScale;
	private static String lastDimension;

	private enum RenderPass
	{
		FILLS,
		BORDERS,
		LABELS
	}

	/* Camera is the origin, camX/camZ are coords of a block camera is centered on, scale is count of window pixels per block */
	public static void render(GuiGraphics guiGraphics, double camX, double camZ, double scale, String currentDimension)
	{
		Minecraft mc = Minecraft.getInstance();
		List<Zone> zones = BordersOnXaeroMapClient.getAllZones();

		lastCamX = camX;
		lastCamZ = camZ;
		lastScale = scale;
		lastDimension = currentDimension;

		if (zones == null || !BordersOnXaeroMapClient.isAllZonesVisible()) return;

		double guiScale = mc.getWindow().getGuiScale();
		double windowHalfWidth = mc.getWindow().getWidth() / 2.0 / scale;
		double windowHalfHeight = mc.getWindow().getHeight() / 2.0 / scale;

		// Visible viewport rectangle in world space
		double left = camX - windowHalfWidth;
		double right = camX + windowHalfWidth;
		double top = camZ - windowHalfHeight;
		double bottom = camZ + windowHalfHeight;

		double borderThickness = Math.min(3 / scale, 4); // 3 physical pixels, capped at max 4 world blocks thick

		VertexConsumer vc = guiGraphics.bufferSource().getBuffer(RenderType.gui());
		Matrix4f m = guiGraphics.pose().last().pose();

		// Filter to current dimension
		List<ZoneRenderData> zonesRenderData = new ArrayList<>();

		for (Zone zone : zones)
		{
			if (!zone.getDimension().equals(currentDimension)) continue;
			zonesRenderData.add(new ZoneRenderData(zone, getZoneCache(zone),
				ColorTools.getColor(zone.getBorderColor(), ColorPurpose.BORDER),
				ColorTools.getColor(zone.getFillColor(), ColorPurpose.FILL),
				ColorTools.getColor(zone.getLabelColor(), ColorPurpose.LABEL)));
		}

		for (RenderPass currentPass : RenderPass.values())
		{
			for (ZoneRenderData zoneRenderData : zonesRenderData)
			{
				ZoneCache zoneCache = zoneRenderData.cache;

				if (currentPass == RenderPass.FILLS || currentPass == RenderPass.BORDERS)
				{
					if (zoneRenderData.zone.getShapeType() == ZoneShapeType.VECTOR)
						continue;

					for (int i = 0; i < zoneCache.idsOrPoints.length; i++)
					{
						double x0 = ChunkPos.getX(zoneCache.idsOrPoints[i]) * 16;
						double z0 = ChunkPos.getZ(zoneCache.idsOrPoints[i]) * 16;

						double x1 = x0 + 16;
						double z1 = z0 + 16;

						// Skip chunk draw if it is completely off-screen
						if (x1 < left || x0 > right || z1 < top || z0 > bottom) continue;

						// Skip chunk fill draw if it is fully transparent
						if (currentPass == RenderPass.FILLS && (zoneRenderData.fillColor >>> 24) != 0)
							drawRect(vc, m, camX, camZ, x0, z0, x1, z1, zoneRenderData.fillColor);

						if (currentPass == RenderPass.BORDERS)
						{
							// Mask for borders drawing (0 - no border, 1 - top, 2 - bottom, 4 - left, 8 - right, 15 - all sides)
							int mask = zoneCache.masks[i];

							// Extension by borderThickness for inner convex corners
							double	extLeft = (mask & LEFT) == 0 ? borderThickness : 0,
										extRight = (mask & RIGHT) == 0 ? borderThickness : 0,
										extTop = (mask & TOP) == 0 ? borderThickness : 0,
										extBottom = (mask & BOTTOM) == 0 ? borderThickness : 0;

							if ((mask & TOP) != 0)		drawRect(vc, m, camX, camZ, x0 - extLeft, z0, x1 + extRight, z0 + borderThickness, zoneRenderData.borderColor);
							if ((mask & BOTTOM) != 0)	drawRect(vc, m, camX, camZ, x0 - extLeft, z1 - borderThickness, x1 + extRight, z1, zoneRenderData.borderColor);
							if ((mask & LEFT) != 0)		drawRect(vc, m, camX, camZ, x0, z0 - extTop, x0 + borderThickness, z1 + extBottom, zoneRenderData.borderColor);
							if ((mask & RIGHT) != 0)	drawRect(vc, m, camX, camZ, x1 - borderThickness, z0 - extTop, x1, z1 + extBottom, zoneRenderData.borderColor);
						}
					}
				}
				else if (currentPass == RenderPass.LABELS)
				{
					Font font = mc.font;
					PoseStack pose = guiGraphics.pose();
					String zoneName = zoneRenderData.zone.getName();

					double baseFontSize = guiScale / scale;
					int backdropPadding = 2;

					if (zoneRenderData.zone.getShapeType() == ZoneShapeType.VECTOR)
						continue;

					for (ZonePart part : zoneCache.parts)
					{
						double	partLeft = part.minX * 16,
									partRight = (part.maxX + 1) * 16,
									partTop = part.minZ * 16,
									partBottom = (part.maxZ + 1) * 16;

						// Skip label draw if this part is completely off-screen
						if (partRight < left || partLeft > right || partBottom < top || partTop > bottom) continue;

						double	lx = part.labelX * 16 + 8,
									lz = part.labelZ * 16 + 8;

						double availableWidthBlocks = 2 * Math.min(lx - partLeft, partRight - lx);
						double wrapWidthFontPixels = availableWidthBlocks / baseFontSize;

						List<FormattedCharSequence> nameLines = wrapText(font, zoneName, wrapWidthFontPixels);

						int textWidth = nameLines.stream().mapToInt(font::width).max().orElse(0);
						double fontSize = clampFontSizeToWidth(baseFontSize, availableWidthBlocks, textWidth, backdropPadding);

						if (fontSize * font.lineHeight * scale >= MIN_LABEL_HEIGHT)
							drawLabel(guiGraphics, pose, font, nameLines, zoneRenderData.labelColor, camX, camZ, lx, lz, fontSize);
					}
				}
			}
		}

		guiGraphics.flush();
	}

	private static double clampFontSizeToWidth(double fontSize, double availableWidthBlocks, int textWidth, int backdropPadding)
	{
		double neededFontUnits = textWidth + backdropPadding * 2;
		return neededFontUnits <= 0 || availableWidthBlocks <= 0 ? fontSize : Math.min(fontSize, availableWidthBlocks / neededFontUnits);
	}

	private static List<FormattedCharSequence> wrapText(Font font, String text, double maxWidthFontPixels)
	{
		List<FormattedCharSequence> lines = new ArrayList<>();
		String[] words = text.split("\\s+");
		StringBuilder currentLine = new StringBuilder();

		for (String word : words)
		{
			if (word.isEmpty()) continue;

			String candidate = currentLine.isEmpty() ? word : currentLine + " " + word;

			if (!currentLine.isEmpty() && font.width(candidate) > maxWidthFontPixels)
			{
				lines.add(Component.literal(currentLine.toString()).getVisualOrderText());
				currentLine = new StringBuilder(word);
			}
			else currentLine = new StringBuilder(candidate);
		}

		if (!currentLine.isEmpty()) lines.add(Component.literal(currentLine.toString()).getVisualOrderText());

		return lines;
	}

	private static void drawLabel(GuiGraphics guiGraphics, PoseStack pose, Font font, List<FormattedCharSequence> lines, int color,
		double camX, double camZ, double worldX, double worldZ, double fontSize)
	{
		int backdropPadding = 2; // In font units
		int backdropColor = 0x99000000; // 60% opacity
		int lineHeight = font.lineHeight;

		int maxLineWidth = lines.stream().mapToInt(font::width).max().orElse(0);
		int totalTextHeight = lines.size() * lineHeight;

		pose.pushPose();
		pose.translate((float)(worldX - camX), (float)(worldZ - camZ), 0);
		pose.scale((float)fontSize, (float)fontSize, 1);

		guiGraphics.fill(-maxLineWidth / 2 - backdropPadding,
			-totalTextHeight / 2 - backdropPadding,
			maxLineWidth / 2 + backdropPadding,
			totalTextHeight / 2 + backdropPadding,
			backdropColor);

		for (int i = 0; i < lines.size(); i++)
		{
			int lineWidth = font.width(lines.get(i));
			int lineY = -totalTextHeight / 2 + i * lineHeight;
			guiGraphics.drawString(font, lines.get(i), -lineWidth / 2, lineY, color, false);
		}

		pose.popPose();
	}

	private static void drawRect(VertexConsumer vc, Matrix4f m, double camX, double camZ, double x0, double z0, double x1, double z1, int color)
	{
		float fx0 = (float)(x0 - camX), fz0 = (float)(z0 - camZ);
		float fx1 = (float)(x1 - camX), fz1 = (float)(z1 - camZ);

		vc.addVertex(m, fx0, fz0, 0).setColor(color);
		vc.addVertex(m, fx0, fz1, 0).setColor(color);
		vc.addVertex(m, fx1, fz1, 0).setColor(color);
		vc.addVertex(m, fx1, fz0, 0).setColor(color);
	}

	/**
	 * Returns a ZoneCache for the given zone, building it if necessary
	 * @param zone Zone to get the cache for
	 * @return ZoneCache for the given zone
	 */
	private static ZoneCache getZoneCache(Zone zone)
	{
		ZoneCache cache = CACHE.get(zone);

		int currentSize = zone.getShapeType() == ZoneShapeType.CHUNKS
			? zone.getChunkIds().size()
			: 0/* zone.getVectorParts().stream().mapToInt(List::size).sum() */;

		/* int currentPartCount = zone.getShapeType() == ZoneShapeType.VECTOR ? zone.getVectorParts().size() : 0; */

		if (cache == null || cache.shapeType != zone.getShapeType() || cache.idsOrPoints.length != currentSize /* || cache.partCount != currentPartCount */)
		{
			cache = buildZoneCache(zone);
			CACHE.put(zone, cache);
		}

		return cache;
	}

	/**
	 * Builds a ZoneCache for the given zone, calculating the border masks and parts (CHUNKS)
	 * or the triangulated polygon (VECTOR)
	 * @param zone Zone to build the cache for
	 * @return ZoneCache for the given zone
	 */
	private static ZoneCache buildZoneCache(Zone zone)
	{
		Set<Long> set = zone.getChunkIds();
		ZoneCache cache = new ZoneCache();
		cache.shapeType = ZoneShapeType.CHUNKS;
		cache.idsOrPoints = new long[set.size()];
		//cache.partCount = 0;
		cache.masks = new byte[set.size()];

		int i = 0;

		for (long id : set)
		{
			int x = ChunkPos.getX(id);
			int z = ChunkPos.getZ(id);
			int mask = 0;

			if (!set.contains(ChunkPos.asLong(x, z - 1))) mask |= TOP;
			if (!set.contains(ChunkPos.asLong(x, z + 1))) mask |= BOTTOM;
			if (!set.contains(ChunkPos.asLong(x - 1, z))) mask |= LEFT;
			if (!set.contains(ChunkPos.asLong(x + 1, z))) mask |= RIGHT;

			cache.idsOrPoints[i] = id;
			//cache.partCount = 0;
			cache.masks[i++] = (byte)mask;
		}

		cache.parts = findParts(set);

		return cache;
	}

	/** Groups a zone's chunks into separate parts: count chunks touching edge-to-edge or corner-to-corner as one part */
	private static List<ZonePart> findParts(Set<Long> set)
	{
		List<ZonePart> parts = new ArrayList<>();
		Set<Long> unvisited = new HashSet<>(set);

		while (!unvisited.isEmpty())
		{
			long start = unvisited.iterator().next();
			List<Long> group = new ArrayList<>();
			Deque<Long> queue = new ArrayDeque<>();
			queue.add(start);
			unvisited.remove(start);

			while (!queue.isEmpty())
			{
				long id = queue.poll();
				int x = ChunkPos.getX(id);
				int z = ChunkPos.getZ(id);
				group.add(id);

				for (int dx = -1; dx <= 1; dx++)
				{
					for (int dz = -1; dz <= 1; dz++)
					{
						if (dx == 0 && dz == 0) continue;

						long neighbor = ChunkPos.asLong(x + dx, z + dz);
						if (unvisited.remove(neighbor)) queue.add(neighbor);
					}
				}
			}

			parts.add(buildZonePart(group));
		}

		return parts;
	}

	private static ZonePart buildZonePart(List<Long> group)
	{
		ZonePart part = new ZonePart();

		part.minX = Integer.MAX_VALUE;
		part.maxX = Integer.MIN_VALUE;
		part.minZ = Integer.MAX_VALUE;
		part.maxZ = Integer.MIN_VALUE;

		double avgCenterX = group.stream().mapToDouble(ChunkPos::getX).average().orElse(0);
		double avgCenterZ = group.stream().mapToDouble(ChunkPos::getZ).average().orElse(0);
		double prevDistToCenter = Double.MAX_VALUE;

		// Find a chunk closest to the average center for label placement
		for (int i = 0; i < group.size(); i++)
		{
			long chunkId = group.get(i);
			int chunkX = ChunkPos.getX(chunkId);
			int chunkZ = ChunkPos.getZ(chunkId);

			part.minX = Math.min(part.minX, chunkX);
			part.maxX = Math.max(part.maxX, chunkX);
			part.minZ = Math.min(part.minZ, chunkZ);
			part.maxZ = Math.max(part.maxZ, chunkZ);

			double distToCenter = (chunkX - avgCenterX) * (chunkX - avgCenterX) + (chunkZ - avgCenterZ) * (chunkZ - avgCenterZ);

			if (distToCenter < prevDistToCenter)
			{
				prevDistToCenter = distToCenter;
				part.labelX = chunkX;
				part.labelZ = chunkZ;
			}
		}

		return part;
	}

	public static Zone getZoneAtPoint(double guiMouseX, double guiMouseY)
	{
		List<Zone> zones = BordersOnXaeroMapClient.getAllZones();
		if (zones == null || lastDimension == null) return null;

		double[] world = guiToWorldRaw(guiMouseX, guiMouseY);
		double worldX = world[0], worldZ = world[1];

		for (int i = zones.size() - 1; i >= 0; i--)
		{
			Zone zone = zones.get(i);
			if (!zone.getDimension().equals(lastDimension)) continue;

			if (zone.getShapeType() == ZoneShapeType.CHUNKS
				&& zone.getChunkIds().contains(ChunkPos.asLong(Mth.floor(worldX) >> 4, Mth.floor(worldZ) >> 4)))
				return zone;
			/* else if (zone.getShapeType() == ZoneShapeType.VECTOR)
			{
				ZoneCache cache = getZoneCache(zone);
				for (VectorData vd : cache.vectorParts)
					if (isPointInPolygon(vd, worldX, worldZ))
						return zone;
			} */
		}

		return null;
	}

	// Shared gui -> world conversion, used by hit-testing and by drawing-mode input alike - keeps them from drifting out of sync
	private static double[] guiToWorldRaw(double guiMouseX, double guiMouseY)
	{
		Minecraft mc = Minecraft.getInstance();
		double guiScale = mc.getWindow().getGuiScale();

		double worldX = lastCamX + (guiMouseX * guiScale - mc.getWindow().getWidth() / 2.0) / lastScale;
		double worldZ = lastCamZ + (guiMouseY * guiScale - mc.getWindow().getHeight() / 2.0) / lastScale;

		return new double[] { worldX, worldZ };
	}

	public static ChunkPos guiToChunk(double guiMouseX, double guiMouseY)
	{
		double[] world = guiToWorldRaw(guiMouseX, guiMouseY);
		return new ChunkPos(Mth.floor(world[0]) >> 4, Mth.floor(world[1]) >> 4);
	}

	public static void renderDrawingOverlay(GuiGraphics guiGraphics, double camX, double camZ, double scale, int mouseX, int mouseY)
	{
		if (!BordersOnXaeroMapClient.isInDrawingMode()) return;

		Zone drawingZone = BordersOnXaeroMapClient.getZoneById(ZoneMapInteractions.getSelectedZoneId()).orElse(null);
		VertexConsumer vc = guiGraphics.bufferSource().getBuffer(RenderType.gui());
		Matrix4f m = guiGraphics.pose().last().pose();

		int previewFillColor = drawingZone == null ? ColorTools.withAlpha(Color.RED, (int)(255 * 0.5)) : ColorTools.getColor(drawingZone.getFillColor());

		for (PendingChunkUpdate PendingChunkUpdate : BordersOnXaeroMapClient.getPendingChunkUpdates())
			drawDrawingChunk(vc, m, camX, camZ, PendingChunkUpdate.chunkId, PendingChunkUpdate.newZoneId == null ? ColorTools.withAlpha(Color.RED, (int)(255 * 0.5)) : previewFillColor);

		final Zone newZoneBeingDrawn = BordersOnXaeroMapClient.getNewZoneBeingDrawn();

		if (newZoneBeingDrawn != null)
		{
			for (long chunkId : newZoneBeingDrawn.getChunkIds())
				drawDrawingChunk(vc, m, camX, camZ, chunkId, ColorTools.getColor(newZoneBeingDrawn.getFillColor()));
		}

		guiGraphics.flush();
	}

	private static void drawDrawingChunk(VertexConsumer vc, Matrix4f m, double camX, double camZ, long chunkId, int fillColor)
	{
		double x0 = ChunkPos.getX(chunkId) * 16;
		double z0 = ChunkPos.getZ(chunkId) * 16;
		drawRect(vc, m, camX, camZ, x0, z0, x0 + 16, z0 + 16, fillColor);
	}
}