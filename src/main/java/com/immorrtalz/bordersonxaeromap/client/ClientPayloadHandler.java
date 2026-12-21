package com.immorrtalz.bordersonxaeromap.client;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMap;
import com.immorrtalz.bordersonxaeromap.ModClient;
import com.immorrtalz.bordersonxaeromap.common.PendingChunkUpdate;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.events.S2CChunkUpdatesSyncEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CErrorEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CZonesSyncEventData;
import com.immorrtalz.bordersonxaeromap.events.data.ChunkUpdatesData;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.MainThreadPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ClientPayloadHandler
{
	private static final Gson gson = new Gson();

	public static void register(final RegisterPayloadHandlersEvent event)
	{
		final PayloadRegistrar registrar = event.registrar("1");

		registrar.playToClient(
			S2CErrorEventData.TYPE,
			S2CErrorEventData.STREAM_CODEC,
			new MainThreadPayloadHandler<>(ClientPayloadHandler::handleS2CErrorEvent));

		registrar.playToClient(
			S2CZonesSyncEventData.TYPE,
			S2CZonesSyncEventData.STREAM_CODEC,
			new MainThreadPayloadHandler<>(ClientPayloadHandler::handleS2CZonesSyncEvent));

		registrar.playToClient(
			S2CChunkUpdatesSyncEventData.TYPE,
			S2CChunkUpdatesSyncEventData.STREAM_CODEC,
			new MainThreadPayloadHandler<>(ClientPayloadHandler::handleS2CChunkUpdatesSyncEvent));
	}

	public static void handleS2CErrorEvent(final S2CErrorEventData data, final IPayloadContext context)
	{
		String message = data.message();

		BordersOnXaeroMap.LOGGER.info("Received an error from the server: \"{}`\"", message);
	}

	public static void handleS2CZonesSyncEvent(final S2CZonesSyncEventData data, final IPayloadContext context)
	{
		boolean isPartial = data.isPartial();
		boolean isDeletion = data.isDeletion();
		String jsonData = data.jsonData();
		List<Zone> zones = gson.fromJson(jsonData, new TypeToken<List<Zone>>() {}.getType());

		if (isPartial) ModClient.processZonesSync(zones, isDeletion, false);
		else ModClient.setAllZones(zones);

		BordersOnXaeroMap.LOGGER.info("Received zones sync from the server: partial={}, json={}", isPartial, jsonData);
	}

	public static void handleS2CChunkUpdatesSyncEvent(final S2CChunkUpdatesSyncEventData data, final IPayloadContext context)
	{
		ChunkUpdatesData chunkUpdatesJson = gson.fromJson(data.chunkUpdatesJson(), ChunkUpdatesData.class);
		Set<PendingChunkUpdate> chunkUpdates = chunkUpdatesJson.chunkUpdates();
		List<Zone> allZones = ModClient.getAllZones();

		for (PendingChunkUpdate pendingChunkUpdate : chunkUpdates)
		{
			final Zone oldZone = pendingChunkUpdate.oldZoneId == null ? null : ModClient.getZoneById(pendingChunkUpdate.oldZoneId, allZones).orElse(null);
			final Zone newZone = pendingChunkUpdate.newZoneId == null ? null : ModClient.getZoneById(pendingChunkUpdate.newZoneId, allZones).orElse(null);
			final UUID contextPlayerUuid = context.player().getUUID();

			if (oldZone == null || oldZone.isOwner(contextPlayerUuid))
			{
				ModClient.getZoneByChunkId(pendingChunkUpdate.chunkId, allZones)
					.ifPresent(zone -> zone.removeChunkId(pendingChunkUpdate.chunkId));

				if (newZone != null && newZone.isOwner(contextPlayerUuid))
					ModClient.getZoneById(pendingChunkUpdate.newZoneId, allZones).ifPresent(zone -> zone.addChunkId(pendingChunkUpdate.chunkId));
			}
		}

		ModClient.setAllZones(allZones);

		BordersOnXaeroMap.LOGGER.info("Received chunk updates sync from the server: changed {} chunk(-s)", chunkUpdates.size());
	}
}