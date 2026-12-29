/* This file contains AI-generated content */

package com.immorrtalz.bordersonxaeromap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.common.Zone;
import com.immorrtalz.bordersonxaeromap.common.ZonePrivacyType;
import com.immorrtalz.bordersonxaeromap.common.ZoneShapeType;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class ZoneSavedData extends SavedData
{
	private static final String FILE_NAME = BordersOnXaeroMap.MODID + "_zones";
	private static final Factory<ZoneSavedData> FACTORY = new Factory<>(ZoneSavedData::new, ZoneSavedData::load);

	private List<Zone> zones = new ArrayList<>();
	List<Zone> getZones() { return Collections.unmodifiableList(zones); }

	void setZones(Collection<Zone> updated)
	{
		zones = new ArrayList<>(updated);
		setDirty();
	}

	private ZoneSavedData() {}

	static ZoneSavedData get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE_NAME); }

	boolean add(Zone zone)
	{
		if (zone.getBlocksArea() == 0)
			return false;

		zones.add(zone);
		setDirty();
		return true;
	}

	boolean edit(Zone zone)
	{
		if (zone.getBlocksArea() == 0)
			return delete(zone.getId());

		zones.removeIf(z -> z.getId() == zone.getId());
		zones.add(zone);
		setDirty();
		return true;
	}

	boolean delete(long id)
	{
		if (zones.removeIf(z -> z.getId() == id))
		{
			setDirty();
			return true;
		}

		return false;
	}

	@Override
	public CompoundTag save(CompoundTag root, HolderLookup.Provider registries)
	{
		ListTag entries = new ListTag();

		for (Zone zone : zones)
		{
			CompoundTag entry = new CompoundTag();

			entry.putLong("id", zone.getId());
			entry.putString("dimension", zone.getDimension());
			entry.putString("name", zone.getName());

			if (zone.getOwnerUuid() != null)
				entry.putUUID("ownerUuid", zone.getOwnerUuid());

			entry.putString("shapeType", zone.getShapeType().name());
			entry.putString("privacyType", zone.getPrivacyType().name());
			entry.putString("borderColor", zone.getBorderColor().name());
			entry.putString("fillColor", zone.getFillColor().name());
			entry.putLongArray("chunkIds", zone.getChunkIds().stream().mapToLong(Long::longValue).toArray());

			entries.add(entry);
		}

		root.put("zones", entries);
		return root;
	}

	private static ZoneSavedData load(CompoundTag root, HolderLookup.Provider registries)
	{
		ZoneSavedData data = new ZoneSavedData();
		ListTag entries = root.getList("zones", Tag.TAG_COMPOUND);

		for (int i = 0; i < entries.size(); i++)
		{
			CompoundTag entry = entries.getCompound(i);
			Set<Long> chunks = new HashSet<>();

			for (long id : entry.getLongArray("chunkIds"))
				chunks.add(id);

			data.zones.add(new Zone(
				entry.getLong("id"),
				entry.getString("dimension"),
				entry.getString("name"),
				entry.hasUUID("ownerUuid") ? entry.getUUID("ownerUuid") : null,
				ZoneShapeType.valueOf(entry.getString("shapeType")),
				ZonePrivacyType.valueOf(entry.getString("privacyType")),
				Color.valueOf(entry.getString("borderColor")),
				Color.valueOf(entry.getString("fillColor")),
				chunks));
		}

		return data;
	}
}