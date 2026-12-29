package com.immorrtalz.bordersonxaeromap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.Gson;
import com.immorrtalz.bordersonxaeromap.client.ZoneMapInteractions;
import com.immorrtalz.bordersonxaeromap.common.PendingChunkUpdate;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.events.C2SChunkUpdatesRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneCreationRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneDeletionRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneEditRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.data.ChunkUpdatesData;
import com.immorrtalz.bordersonxaeromap.events.data.ZoneCreationData;
import com.immorrtalz.bordersonxaeromap.events.data.ZoneEditData;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public class ModClient
{
	private static final Gson GSON = new Gson();

	private static List<Zone> allZones = new ArrayList<>();
	public static List<Zone> getAllZones() { return allZones; }
	public static void setAllZones(List<Zone> zones) { allZones = new ArrayList<>(zones); }

	public static Optional<Zone> getZoneById(long zoneId, Collection<Zone> zones)
		{ return newZoneBeingDrawn == null ? zones.stream().filter(z -> z.getId() == zoneId).findFirst() : Optional.ofNullable(newZoneBeingDrawn); }
	public static Optional<Zone> getZoneById(long zoneId) { return getZoneById(zoneId, allZones); }

	public static Optional<Zone> getZoneByChunkId(long chunkId, List<Zone> zones) { return zones.stream().filter(z -> z.getChunkIds().contains(chunkId)).findFirst(); }
	public static Optional<Zone> getZoneByChunkId(long chunkId) { return getZoneByChunkId(chunkId, allZones); }

	private static UUID playerUuid;
	public static UUID getPlayerUuid() { return playerUuid; }
	private static void updatePlayerUuid() { playerUuid = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getUUID() : null; }

	private static UUID currentWorldId;
	public static UUID getCurrentWorldId() { return currentWorldId; }
	public static void setCurrentWorldId(UUID worldId) { currentWorldId = worldId; }

	// Prevents weird stuff and race conditions with zones sync. Player edit -> send to server -> cannot edit until sync -> sync from server -> can edit again
	public static boolean canChangeZones = true;

	private static boolean allZonesVisible = true;
	private static int nextTempZoneId = -1;

	private static boolean inDrawingMode = false;

	private static final Set<PendingChunkUpdate> pendingChunkUpdates = new HashSet<>();
	public static Set<PendingChunkUpdate> getPendingChunkUpdates() { return pendingChunkUpdates; }

	private static @Nullable Zone newZoneBeingDrawn = null; // Local-only zone which is being drawn
	public static Optional<Zone> getNewZoneBeingDrawn() { return Optional.ofNullable(newZoneBeingDrawn); }
	public static void setNewZoneBeingDrawn(@Nullable Zone zone) { newZoneBeingDrawn = zone; }

	public static final ResourceLocation GUI_TEXTURE = ResourceLocation.fromNamespaceAndPath(BordersOnXaeroMap.MODID, "gui/gui.png");

	private ModClient() {}

	public static void init(IEventBus modEventBus) { modEventBus.addListener(ModClient::onClientSetup); }

	private static void onClientSetup(FMLClientSetupEvent event)
	{
		allZones = new ArrayList<>();

		NeoForge.EVENT_BUS.addListener(ModClient::onClientLoggedIn);
		NeoForge.EVENT_BUS.addListener(ModClient::onClientLoggedOut);
		NeoForge.EVENT_BUS.addListener(ZoneMapInteractions::onMousePressed);
		NeoForge.EVENT_BUS.addListener(ZoneMapInteractions::onMouseReleased);
		NeoForge.EVENT_BUS.addListener(ZoneMapInteractions::onMouseDragged);
		/* NeoForge.EVENT_BUS.addListener(ZoneMapInteractions::onKeyPressed); */

		updatePlayerUuid();

		BordersOnXaeroMap.LOGGER.info("BordersOnXaeroMap client initialized.");
	}

	private static void onClientLoggedIn(LoggingIn event)
	{
		BordersOnXaeroMap.LOGGER.info("Client (self) joined a server.");
		updatePlayerUuid();
	}

	private static void onClientLoggedOut(LoggingOut event)
	{
		allZones = new ArrayList<>();
		canChangeZones = true;
		inDrawingMode = false;
		nextTempZoneId = -1;

		updatePlayerUuid();

		BordersOnXaeroMap.LOGGER.info("Client (self) left a server.");
	}

	public static void processZonesSync(List<Zone> receivedZones, boolean isDeletion, boolean isLocalSync)
	{
		allZones.removeIf(existingZone -> existingZone.getId() < 0);

		receivedZones.forEach(receivedZone ->
		{
			allZones.removeIf(existingZone -> existingZone.getId() == receivedZone.getId());
			if (!isDeletion) allZones.add(receivedZone);
		});

		if (!isLocalSync) canChangeZones = true;
	}

	public static boolean isAllZonesVisible() { return allZonesVisible; }
	public static void setAllZonesVisible(boolean visible) { allZonesVisible = visible; }

	public static boolean isInDrawingMode() { return inDrawingMode; }
	public static void setInDrawingMode(boolean drawing) { inDrawingMode = drawing; }

	// Temporary client-side ids for new zones until the server assigns real ones after a sync
	public static int nextTempZoneId() { return nextTempZoneId--; }

	public static void addPendingChunk(long chunkId, @Nullable Long oldZoneId, @Nullable Long newZoneId)
		{ pendingChunkUpdates.add(new PendingChunkUpdate(chunkId, oldZoneId, newZoneId)); }
	public static void removePendingChunk(long chunkId) { pendingChunkUpdates.removeIf(p -> p.chunkId == chunkId); }
	public static void discardPendingChunks() { pendingChunkUpdates.clear(); }

	public static void createZone(Zone zone)
	{
		if (zone == null) return;
		canChangeZones = false;

		ZoneCreationData zoneData = new ZoneCreationData(zone.getId(), zone.getDimension(), zone.getName(), zone.getShapeType().name(),
			zone.getPrivacyType().name(), zone.getBorderColor().name(), zone.getFillColor().name(), zone.getChunkIds());

		newZoneBeingDrawn = null;

		PacketDistributor.sendToServer(new C2SZoneCreationRequestedEventData(GSON.toJson(zoneData)));
	}

	public static void applyZoneEdit(Zone originalZone, Zone editedZone)
	{
		canChangeZones = false;

		final @Nullable String newName = originalZone.getName() != editedZone.getName()								? editedZone.getName() : null;
		final @Nullable String newShape = originalZone.getShapeType() != editedZone.getShapeType()				? editedZone.getShapeType().name() : null;
		final @Nullable String newPrivacy = originalZone.getPrivacyType() != editedZone.getPrivacyType()		? editedZone.getPrivacyType().name() : null;
		final @Nullable String newBorderColor = originalZone.getBorderColor() != editedZone.getBorderColor()	? editedZone.getBorderColor().name() : null;
		final @Nullable String newFillColor = originalZone.getFillColor() != editedZone.getFillColor()			? editedZone.getFillColor().name() : null;

		boolean nothingChanged = newName == null && newShape == null && newPrivacy == null && newBorderColor == null && newFillColor == null;
		if (nothingChanged) return;

		ZoneEditData zoneData = new ZoneEditData(editedZone.getId(), newName, newShape, newPrivacy, newBorderColor, newFillColor);
		PacketDistributor.sendToServer(new C2SZoneEditRequestedEventData(GSON.toJson(zoneData)));
	}

	public static void applyPendingChunkUpdates()
	{
		if (!pendingChunkUpdates.isEmpty())
		{
			ChunkUpdatesData chunkUpdates = new ChunkUpdatesData(Set.copyOf(pendingChunkUpdates));
			PacketDistributor.sendToServer(new C2SChunkUpdatesRequestedEventData(GSON.toJson(chunkUpdates)));
			discardPendingChunks();
		}
	}

	public static void deleteZone(long zoneId)
	{
		canChangeZones = false;
		Zone zone = ModClient.getZoneById(zoneId).orElse(null);

		if (zone != null && zone.isOwner())
			PacketDistributor.sendToServer(new C2SZoneDeletionRequestedEventData(zoneId));
	}
}