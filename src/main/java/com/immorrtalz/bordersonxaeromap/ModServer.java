package com.immorrtalz.bordersonxaeromap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.google.gson.Gson;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.events.S2CZonesSyncEventData;
import com.immorrtalz.bordersonxaeromap.common.ZonePrivacyType;
import com.immorrtalz.bordersonxaeromap.common.ZoneShapeType;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public class ModServer
{
	private static Gson gson;

	private static List<Zone> allZones = new ArrayList<>();
	public static List<Zone> getAllZones() { return allZones; }
	public static void setAllZones(List<Zone> zones) { allZones = new ArrayList<>(zones); }

	public static Optional<Zone> getZoneById(long zoneId, Collection<Zone> zones) { return zones.stream().filter(z -> z.getId() == zoneId).findFirst(); }
	public static Optional<Zone> getZoneById(long zoneId) { return getZoneById(zoneId, allZones); }

	public static Optional<Zone> getZoneByChunkId(long chunkId, List<Zone> zones) { return zones.stream().filter(z -> z.getChunkIds().contains(chunkId)).findFirst(); }
	public static Optional<Zone> getZoneByChunkId(long chunkId) { return getZoneByChunkId(chunkId, allZones); }

	private ModServer() {}

	public static void init(IEventBus modEventBus)
	{
		gson = new Gson();

		NeoForge.EVENT_BUS.addListener(ModServer::onServerStarting);
		NeoForge.EVENT_BUS.addListener(ModServer::onServerStopping);
		NeoForge.EVENT_BUS.addListener(ModServer::onClientConnectedToServer);
	}

	static void onServerStarting(ServerStartingEvent event)
	{
		allZones = new ArrayList<>();

		allZones.add(new Zone(2, "minecraft:overworld",
			"Some chunky zone", "63643417-01ac-44e0-9fbd-7032213c2eb3", ZoneShapeType.CHUNKS, ZonePrivacyType.PRIVATE,
			Color.PURPLE, Color.PURPLE,
			Set.of(ChunkPos.asLong(0, 0), ChunkPos.asLong(1, 0), ChunkPos.asLong(0, 1), ChunkPos.asLong(0, 2), ChunkPos.asLong(-1, 4))));

		allZones.add(new Zone(5, "minecraft:overworld",
			"Black", "63643417-01ac-44e0-9fbd-7032213c2eb3", ZoneShapeType.CHUNKS, ZonePrivacyType.PRIVATE,
			Color.WHITE, Color.WHITE,
			Set.of(ChunkPos.asLong(-2, 2), ChunkPos.asLong(-3, 2), ChunkPos.asLong(-4, 1))));

		allZones.add(new Zone(3, "minecraft:overworld",
			"meow~", "63643417-01ac-44e0-9fbd-7032213c2eb3", ZoneShapeType.CHUNKS, ZonePrivacyType.PRIVATE,
			Color.LIME, Color.LIME,
			Set.of(ChunkPos.asLong(0, -2), ChunkPos.asLong(1, -3))));

		allZones.add(new Zone(1, "minecraft:the_nether",
			"devil meow~", "63643417-01ac-44e0-9fbd-7032213c2eb3", ZoneShapeType.CHUNKS, ZonePrivacyType.PRIVATE,
			Color.BLACK, Color.LIGHT_BLUE,
			Set.of(ChunkPos.asLong(1, -1), ChunkPos.asLong(2, -3))));

		allZones.add(new Zone(6, "minecraft:the_end",
			"end meow~", "63643417-01ac-44e0-9fbd-7032213c2eb3", ZoneShapeType.CHUNKS, ZonePrivacyType.PRIVATE,
			Color.YELLOW, Color.BROWN,
			Set.of(ChunkPos.asLong(-3, 0), ChunkPos.asLong(-2, 0))));

		/* Zone vectorZone = new Zone(4, "minecraft:overworld",
			"Some vectorized zone", "63643417-01ac-44e0-9fbd-7032213c2eb3", ZoneShapeType.VECTOR, ZonePrivacyType.PRIVATE,
			Color.RED, Color.RED, Set.of());

		vectorZone.addVectorPart(List.of(
			Zone.getPointAsLong(48, 32),
			Zone.getPointAsLong(64, 48),
			Zone.getPointAsLong(56, 72),
			Zone.getPointAsLong(40, 80)));

		vectorZone.addVectorPart(List.of(
			Zone.getPointAsLong(80, 32),
			Zone.getPointAsLong(96, 48),
			Zone.getPointAsLong(88, 72),
			Zone.getPointAsLong(72, 80)));

		allZones.add(vectorZone); */

		allZones.add(new Zone(12, "minecraft:overworld",
			"Zone of another player", "12345678-1234-1234-1234-123456789012", ZoneShapeType.CHUNKS, ZonePrivacyType.PRIVATE,
			Color.RED, Color.RED,
			Set.of(ChunkPos.asLong(-3, -2), ChunkPos.asLong(-3, -3), ChunkPos.asLong(-4, -3))));

		BordersOnXaeroMap.LOGGER.info("BordersOnXaeroMap server initialized");
	}

	static void onServerStopping(ServerStoppingEvent event) { allZones.clear(); }

	static void onClientConnectedToServer(PlayerEvent.PlayerLoggedInEvent event)
	{
		ServerPlayer serverPlayer = (ServerPlayer)event.getEntity();

		String zonesJson = gson.toJson(getAllZones());
		PacketDistributor.sendToPlayer(serverPlayer, new S2CZonesSyncEventData(false, false, zonesJson));

		BordersOnXaeroMap.LOGGER.info("Player {} joined a server, sent world identity + all zones sync.", serverPlayer.getUUID().toString());
	}

	public static void addZone(Zone newZone)
	{
		allZones.add(newZone);
		BordersOnXaeroMap.LOGGER.info("Created a new zone: id={}, name={}", newZone.getId(), newZone.getName());
	}

	public static void editZone(Zone editedZone)
	{
		allZones.removeIf(existingZone -> existingZone.getId() == editedZone.getId());

		if (editedZone.getChunkIds().size() > 0)
		{
			allZones.add(editedZone);
			BordersOnXaeroMap.LOGGER.info("Edited a zone: id={}, name={}", editedZone.getId(), editedZone.getName());
		}
		else BordersOnXaeroMap.LOGGER.info("Deleted a zone since it has no chunks: id={}, name={}", editedZone.getId(), editedZone.getName());
	}

	public static void deleteZone(Zone zoneToDelete)
	{
		allZones.removeIf(existingZone -> existingZone.getId() == zoneToDelete.getId());
		BordersOnXaeroMap.LOGGER.info("Deleted a zone: id={}, name={}", zoneToDelete.getId(), zoneToDelete.getName());
	}

	public static long getNextAvailableZoneId()
	{
		long nextId = 1;
		while (getZoneById(nextId).isPresent()) nextId++;
		return nextId;
	}
}