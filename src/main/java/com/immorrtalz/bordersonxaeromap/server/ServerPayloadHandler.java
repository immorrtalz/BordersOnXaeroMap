package com.immorrtalz.bordersonxaeromap.server;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMap;
import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMapServer;
import com.immorrtalz.bordersonxaeromap.common.ChunkUpdatesForJson;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.common.PendingChunkUpdate;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.common.ZoneCreationData;
import com.immorrtalz.bordersonxaeromap.common.ZoneEditData;
import com.immorrtalz.bordersonxaeromap.common.ZonePrivacyType;
import com.immorrtalz.bordersonxaeromap.common.ZoneShapeType;
import com.immorrtalz.bordersonxaeromap.events.C2SChunkUpdatesRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneCreationRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneDeletionRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneEditRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CChunkUpdatesSyncEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CZonesSyncEventData;

import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.MainThreadPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ServerPayloadHandler
{
	private static final Gson gson = new Gson();

	public static void register(final RegisterPayloadHandlersEvent event)
	{
		final PayloadRegistrar registrar = event.registrar("1");

		registrar.playToServer(
			C2SZoneCreationRequestedEventData.TYPE,
			C2SZoneCreationRequestedEventData.STREAM_CODEC,
			new MainThreadPayloadHandler<>(ServerPayloadHandler::handleC2SZoneCreationRequestedEvent));

		registrar.playToServer(
			C2SZoneEditRequestedEventData.TYPE,
			C2SZoneEditRequestedEventData.STREAM_CODEC,
			new MainThreadPayloadHandler<>(ServerPayloadHandler::handleC2SZoneEditRequestedEvent));

		registrar.playToServer(
			C2SChunkUpdatesRequestedEventData.TYPE,
			C2SChunkUpdatesRequestedEventData.STREAM_CODEC,
			new MainThreadPayloadHandler<>(ServerPayloadHandler::handleC2SChunkUpdatesRequestedEvent));

		registrar.playToServer(
			C2SZoneDeletionRequestedEventData.TYPE,
			C2SZoneDeletionRequestedEventData.STREAM_CODEC,
			new MainThreadPayloadHandler<>(ServerPayloadHandler::handleC2SZoneDeletionRequestedEvent));
	}

	public static void handleC2SZoneCreationRequestedEvent(final C2SZoneCreationRequestedEventData data, final IPayloadContext context)
	{
		ZoneCreationData zoneData = gson.fromJson(data.zoneJson(), ZoneCreationData.class);

		String dimension = zoneData.dimension();
		ZoneShapeType shapeType = ZoneShapeType.valueOf(zoneData.shapeType());
		ZonePrivacyType privacyType = ZonePrivacyType.valueOf(zoneData.privacyType());
		Color borderColor = Color.valueOf(zoneData.borderColor());
		Color fillColor = Color.valueOf(zoneData.fillColor());
		Set<Long> chunkIds = zoneData.chunkIds();
		Set<Long> zoneIds = BordersOnXaeroMapServer.getAllZones().stream().map(Zone::getId).collect(Collectors.toSet());

		//Set<Long> affectedZoneIds = new HashSet<>();
		Set<Zone> affectedZones = new HashSet<>();

		long newZoneId = 1;
		while (zoneIds.contains(newZoneId)) newZoneId++;

		Zone newZone = new Zone(newZoneId, dimension, zoneData.name(), context.player().getUUID(), shapeType, privacyType, borderColor, fillColor, chunkIds);

		for (Long chunkId : chunkIds)
		{
			Set<Zone> zonesContainingChunk = BordersOnXaeroMapServer.getAllZones().stream().filter(z -> z.getChunkIds().contains(chunkId)).collect(Collectors.toSet());

			zonesContainingChunk.stream().filter(z -> z.getOwnerUuid().equals(context.player().getUUID())).forEach(zone ->
			{
				zone.removeChunkId(chunkId);
				affectedZones.add(zone);
			});

			if (zonesContainingChunk.stream().anyMatch(z -> !z.getOwnerUuid().equals(context.player().getUUID())))
			{
				newZone.removeChunkId(chunkId);
				continue;
			}
		}

		for (Zone affectedZone : affectedZones)
			BordersOnXaeroMapServer.editZone(affectedZone);

		BordersOnXaeroMapServer.addZone(newZone);
		affectedZones.add(newZone);

		String zonesJson = gson.toJson(affectedZones);
		PacketDistributor.sendToAllPlayers(new S2CZonesSyncEventData(true, false, zonesJson));

		BordersOnXaeroMap.LOGGER.info("Received zone creation request from a client: dimension={}, name={}, shapeType={}, privacyType={}, borderColor={}, fillColor={}", dimension, zoneData.name(), shapeType, privacyType, borderColor, fillColor);
	}

	public static void handleC2SZoneEditRequestedEvent(final C2SZoneEditRequestedEventData data, final IPayloadContext context)
	{
		ZoneEditData zoneData = gson.fromJson(data.zoneJson(), ZoneEditData.class);
		Zone existingZone = BordersOnXaeroMapServer.getZoneById(zoneData.zoneId()).orElse(null);
		if (existingZone == null) return;

		if (zoneData.name() != null) existingZone.setName(zoneData.name());
		if (zoneData.shapeType() != null) existingZone.setShapeType(ZoneShapeType.valueOf(zoneData.shapeType()));
		if (zoneData.privacyType() != null) existingZone.setPrivacyType(ZonePrivacyType.valueOf(zoneData.privacyType()));
		if (zoneData.borderColor() != null) existingZone.setBorderColor(Color.valueOf(zoneData.borderColor()));
		if (zoneData.fillColor() != null) existingZone.setFillColor(Color.valueOf(zoneData.fillColor()));

		BordersOnXaeroMapServer.editZone(existingZone);

		String zonesJson = gson.toJson(List.of(existingZone));
		PacketDistributor.sendToAllPlayers(new S2CZonesSyncEventData(true, false, zonesJson));

		BordersOnXaeroMap.LOGGER.info("Received zone edit request from a client: id={}, dimension={}, name={}, shapeType={}, privacyType={}, borderColor={}, fillColor={}",
			existingZone.getId(), existingZone.getDimension(), existingZone.getName(), existingZone.getShapeType(), existingZone.getPrivacyType(),
			existingZone.getBorderColor(), existingZone.getFillColor());
	}

	public static void handleC2SChunkUpdatesRequestedEvent(final C2SChunkUpdatesRequestedEventData data, final IPayloadContext context)
	{
		ChunkUpdatesForJson chunkUpdatesJson = gson.fromJson(data.chunkUpdatesJson(), ChunkUpdatesForJson.class);
		Set<PendingChunkUpdate> chunkUpdates = chunkUpdatesJson.chunkUpdates();
		List<Zone> allZones = BordersOnXaeroMapServer.getAllZones();

		for (PendingChunkUpdate pendingChunkUpdate : chunkUpdates)
		{
			final UUID playerUuid = context.player().getUUID();
			final UUID oldZoneOwnerUuid = pendingChunkUpdate.oldZoneId == null ? null
				: BordersOnXaeroMapServer.getZoneById(pendingChunkUpdate.oldZoneId, allZones).map(Zone::getOwnerUuid).orElse(null);
			final UUID newZoneOwnerUuid = pendingChunkUpdate.newZoneId == null ? null
				: BordersOnXaeroMapServer.getZoneById(pendingChunkUpdate.newZoneId, allZones).map(Zone::getOwnerUuid).orElse(null);

			if (oldZoneOwnerUuid == null || oldZoneOwnerUuid.equals(playerUuid))
			{
				allZones.stream().filter(z -> z.getChunkIds().contains(pendingChunkUpdate.chunkId))
					.forEach(zone -> zone.removeChunkId(pendingChunkUpdate.chunkId));

				if (newZoneOwnerUuid != null && newZoneOwnerUuid.equals(playerUuid))
					BordersOnXaeroMapServer.getZoneById(pendingChunkUpdate.newZoneId, allZones).ifPresent(zone -> zone.addChunkId(pendingChunkUpdate.chunkId));
			}
		}

		BordersOnXaeroMapServer.setAllZones(allZones);
		PacketDistributor.sendToAllPlayers(new S2CChunkUpdatesSyncEventData(gson.toJson(chunkUpdatesJson)));

		BordersOnXaeroMap.LOGGER.info("Received chunk updates request from a client: changed {} chunk(-s)", chunkUpdates.size());
	}

	public static void handleC2SZoneDeletionRequestedEvent(final C2SZoneDeletionRequestedEventData data, final IPayloadContext context)
	{
		long zoneId = data.zoneId();
		Zone existingZone = BordersOnXaeroMapServer.getZoneById(zoneId).orElse(null);
		if (existingZone == null) return;

		BordersOnXaeroMapServer.deleteZone(existingZone);

		String zonesJson = gson.toJson(List.of(existingZone));
		PacketDistributor.sendToAllPlayers(new S2CZonesSyncEventData(true, true, zonesJson));

		BordersOnXaeroMap.LOGGER.info("Received zone deletion request from a client: id={}, name={}", existingZone.getId(), existingZone.getName());
	}
}