package com.immorrtalz.bordersonxaeromap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.google.gson.Gson;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.events.S2CZonesSyncEventData;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class ModServer
{
	private static final Gson GSON = new Gson();

	private ModServer() {}

	public static void init(IEventBus modEventBus) { NeoForge.EVENT_BUS.addListener(ModServer::onClientConnectedToServer); }

	private static ZoneSavedData zoneSavedData()
	{
		final MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		if (server == null) throw new IllegalStateException("No server is running");
		return ZoneSavedData.get(server);
	}

	private static void onClientConnectedToServer(PlayerEvent.PlayerLoggedInEvent event)
	{
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		PacketDistributor.sendToPlayer(player, new S2CZonesSyncEventData(false, false, GSON.toJson(getAllZones())));
		BordersOnXaeroMap.LOGGER.info("Player {} joined a server, sent full sync.", player.getStringUUID());
	}

	public static List<Zone> getAllZones() { return zoneSavedData().getZones(); }
	public static ArrayList<Zone> getAllZonesMutable() { return new ArrayList<>(zoneSavedData().getZones()); }
	public static void setAllZones(Collection<Zone> zones) { zoneSavedData().setZones(zones); }

	public static Optional<Zone> getZoneById(long zoneId, Collection<Zone> zones) { return zones.stream().filter(z -> z.getId() == zoneId).findFirst(); }
	public static Optional<Zone> getZoneById(long zoneId) { return getZoneById(zoneId, getAllZones()); }

	public static Optional<Zone> getZoneByChunkId(long chunkId, Collection<Zone> zones) { return zones.stream().filter(z -> z.hasChunkId(chunkId)).findFirst(); }
	public static Optional<Zone> getZoneByChunkId(long chunkId) { return getZoneByChunkId(chunkId, getAllZones()); }

	public static boolean addZone(Zone zone) { return zoneSavedData().add(zone); }
	public static boolean editZone(Zone zone) { return zoneSavedData().edit(zone); }
	public static boolean deleteZone(Zone zone) { return zoneSavedData().delete(zone.getId()); }

	public static long getNextAvailableZoneId()
	{
		List<Zone> zones = getAllZones();
		long nextId = 1;
		while (getZoneById(nextId, zones).isPresent()) nextId++;
		return nextId;
	}
}