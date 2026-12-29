package com.immorrtalz.bordersonxaeromap.server;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMap;
import com.immorrtalz.bordersonxaeromap.ModServer;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.common.PendingChunkUpdate;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.common.ZonePrivacyType;
import com.immorrtalz.bordersonxaeromap.common.ZoneShapeType;
import com.immorrtalz.bordersonxaeromap.events.C2SChunkUpdatesRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneCreationRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneDeletionRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.C2SZoneEditRequestedEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CChunkUpdatesSyncEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CZonesSyncEventData;
import com.immorrtalz.bordersonxaeromap.events.data.ChunkUpdatesData;
import com.immorrtalz.bordersonxaeromap.events.data.ZoneCreationData;
import com.immorrtalz.bordersonxaeromap.events.data.ZoneEditData;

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
		Set<Zone> affectedZones = new HashSet<>();

		UUID contextPlayerUuid = context.player().getUUID();

		Zone newZone = new Zone(ModServer.getNextAvailableZoneId(), dimension, zoneData.name(), contextPlayerUuid, shapeType, privacyType, borderColor, fillColor, chunkIds);

		for (Long chunkId : chunkIds)
		{
			Set<Zone> zonesContainingChunk = ModServer.getAllZonesMutable().stream().filter(z -> z.getChunkIds().contains(chunkId)).collect(Collectors.toSet());

			zonesContainingChunk.stream().filter(z -> z.isOwner(contextPlayerUuid)).forEach(zone ->
			{
				zone.removeChunkId(chunkId);
				affectedZones.add(zone);
			});

			if (zonesContainingChunk.stream().anyMatch(z -> !z.isOwner(contextPlayerUuid)))
			{
				newZone.removeChunkId(chunkId);
				continue;
			}
		}

		for (Zone affectedZone : affectedZones)
			ModServer.editZone(affectedZone);

		ModServer.addZone(newZone);
		affectedZones.add(newZone);

		String zonesJson = gson.toJson(affectedZones);
		PacketDistributor.sendToAllPlayers(new S2CZonesSyncEventData(true, false, zonesJson));

		BordersOnXaeroMap.LOGGER.info("Received zone creation request from a client: id={}, name={}", newZone.getId(), newZone.getName());
	}

	public static void handleC2SZoneEditRequestedEvent(final C2SZoneEditRequestedEventData data, final IPayloadContext context)
	{
		ZoneEditData zoneData = gson.fromJson(data.zoneJson(), ZoneEditData.class);
		Zone existingZone = ModServer.getZoneById(zoneData.zoneId()).orElse(null);
		if (existingZone == null) return;

		if (zoneData.name() != null) existingZone.setName(zoneData.name());
		if (zoneData.shapeType() != null) existingZone.setShapeType(ZoneShapeType.valueOf(zoneData.shapeType()));
		if (zoneData.privacyType() != null) existingZone.setPrivacyType(ZonePrivacyType.valueOf(zoneData.privacyType()));
		if (zoneData.borderColor() != null) existingZone.setBorderColor(Color.valueOf(zoneData.borderColor()));
		if (zoneData.fillColor() != null) existingZone.setFillColor(Color.valueOf(zoneData.fillColor()));

		ModServer.editZone(existingZone);

		String zonesJson = gson.toJson(List.of(existingZone));
		PacketDistributor.sendToAllPlayers(new S2CZonesSyncEventData(true, false, zonesJson));

		BordersOnXaeroMap.LOGGER.info("Received zone edit request from a client: id={}, name={}", existingZone.getId(), existingZone.getName());
	}

	public static void handleC2SChunkUpdatesRequestedEvent(final C2SChunkUpdatesRequestedEventData data, final IPayloadContext context)
	{
		ChunkUpdatesData chunkUpdatesJson = gson.fromJson(data.chunkUpdatesJson(), ChunkUpdatesData.class);
		Set<PendingChunkUpdate> chunkUpdates = chunkUpdatesJson.chunkUpdates();
		List<Zone> allZones = ModServer.getAllZonesMutable();

		for (PendingChunkUpdate pendingChunkUpdate : chunkUpdates)
		{
			final Zone oldZone = pendingChunkUpdate.oldZoneId == null ? null : ModServer.getZoneById(pendingChunkUpdate.oldZoneId, allZones).orElse(null);
			final Zone newZone = pendingChunkUpdate.newZoneId == null ? null : ModServer.getZoneById(pendingChunkUpdate.newZoneId, allZones).orElse(null);
			final UUID contextPlayerUuid = context.player().getUUID();

			if (oldZone == null || oldZone.isOwner(contextPlayerUuid))
			{
				ModServer.getZoneByChunkId(pendingChunkUpdate.chunkId, allZones)
					.ifPresent(zone -> zone.removeChunkId(pendingChunkUpdate.chunkId));

				if (newZone != null && newZone.isOwner(contextPlayerUuid))
					ModServer.getZoneById(pendingChunkUpdate.newZoneId, allZones).ifPresent(zone -> zone.addChunkId(pendingChunkUpdate.chunkId));
			}
		}

		ModServer.setAllZones(allZones);
		PacketDistributor.sendToAllPlayers(new S2CChunkUpdatesSyncEventData(gson.toJson(chunkUpdatesJson)));

		BordersOnXaeroMap.LOGGER.info("Received chunk updates request from a client: changed {} chunk(-s)", chunkUpdates.size());
	}

	public static void handleC2SZoneDeletionRequestedEvent(final C2SZoneDeletionRequestedEventData data, final IPayloadContext context)
	{
		long zoneId = data.zoneId();
		Zone existingZone = ModServer.getZoneById(zoneId).orElse(null);
		if (existingZone == null) return;

		ModServer.deleteZone(existingZone);

		String zonesJson = gson.toJson(List.of(existingZone));
		PacketDistributor.sendToAllPlayers(new S2CZonesSyncEventData(true, true, zonesJson));

		BordersOnXaeroMap.LOGGER.info("Received zone deletion request from a client: id={}, name={}", existingZone.getId(), existingZone.getName());
	}
}