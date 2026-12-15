package com.immorrtalz.bordersonxaeromap.client;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMap;
import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMapClient;
import com.immorrtalz.bordersonxaeromap.common.ChunkUpdatesForJson;
import com.immorrtalz.bordersonxaeromap.common.PendingChunkUpdate;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.events.S2CChunkUpdatesSyncEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CErrorEventData;
import com.immorrtalz.bordersonxaeromap.events.S2CZonesSyncEventData;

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
		String zonesJson = data.zonesJson();
		List<Zone> zones = gson.fromJson(zonesJson, new TypeToken<List<Zone>>() {}.getType());

		if (isPartial) BordersOnXaeroMapClient.processZonesSync(zones, isDeletion, false);
		else BordersOnXaeroMapClient.setAllZones(zones);

		BordersOnXaeroMap.LOGGER.info("Received zones sync from the server: partial={}, json={}", isPartial, zonesJson);
	}

	public static void handleS2CChunkUpdatesSyncEvent(final S2CChunkUpdatesSyncEventData data, final IPayloadContext context)
	{
		ChunkUpdatesForJson chunkUpdatesJson = gson.fromJson(data.chunkUpdatesJson(), ChunkUpdatesForJson.class);
		Set<PendingChunkUpdate> chunkUpdates = chunkUpdatesJson.chunkUpdates();
		List<Zone> allZones = BordersOnXaeroMapClient.getAllZones();

		for (PendingChunkUpdate pendingChunkUpdate : chunkUpdates)
		{
			final UUID playerUuid = context.player().getUUID();
			final UUID oldZoneOwnerUuid = pendingChunkUpdate.oldZoneId == null ? null
				: allZones.stream().filter(z -> z.getId() == pendingChunkUpdate.oldZoneId).findFirst().map(Zone::getOwnerUuid).orElse(null);
			final UUID newZoneOwnerUuid = pendingChunkUpdate.newZoneId == null ? null
				: allZones.stream().filter(z -> z.getId() == pendingChunkUpdate.newZoneId).findFirst().map(Zone::getOwnerUuid).orElse(null);

			if (oldZoneOwnerUuid == null || oldZoneOwnerUuid.equals(playerUuid))
			{
				allZones.stream().filter(z -> z.getChunkIds().contains(pendingChunkUpdate.chunkId))
					.forEach(zone -> zone.removeChunkId(pendingChunkUpdate.chunkId));

				if (newZoneOwnerUuid != null && newZoneOwnerUuid.equals(playerUuid))
				{
					allZones.stream().filter(z -> z.getId() == pendingChunkUpdate.newZoneId)
						.findFirst().ifPresent(zone -> zone.addChunkId(pendingChunkUpdate.chunkId));
				}
			}
		}

		BordersOnXaeroMapClient.setAllZones(allZones);

		BordersOnXaeroMap.LOGGER.info("Received chunk updates sync from the server: count={}", chunkUpdates.size());
	}
}