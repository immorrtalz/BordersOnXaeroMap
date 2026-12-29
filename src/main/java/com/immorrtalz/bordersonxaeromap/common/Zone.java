package com.immorrtalz.bordersonxaeromap.common;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.joml.Vector2i;

import com.immorrtalz.bordersonxaeromap.ModClient;
import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;
import com.immorrtalz.bordersonxaeromap.events.data.ZoneCreationData;

import net.minecraft.world.level.ChunkPos;

public class Zone
{
	private final long id;
	private final String dimension;
	private String name;
	private final UUID ownerUuid;
	private ZoneShapeType shapeType;
	private ZonePrivacyType privacyType;
	private Color borderColor;
	private Color fillColor;
	private final HashSet<Long> chunkIds;

	public static final int NAME_MAX_LENGTH = 64;
	public static final Set<Character> NAME_ALLOWED_PUNCTUATION = Set.of(' ', '-', '+', '=', '\'', '"', '`', '_', '.', ',', ':', ';', '!', '?', '(', ')', '[', ']', '{', '}', '<', '>', '@', '#', '$', '%', '^', '&', '*', '~', '/', '\\', '|');

	public Zone(long id, String dimension, String name, UUID ownerUuid, ZoneShapeType shapeType, ZonePrivacyType privacyType,
		Color borderColor, Color fillColor, Set<Long> chunkIds)
	{
		this.id = id;
		this.dimension = dimension;
		this.name = name;
		this.ownerUuid = ownerUuid;
		this.shapeType = shapeType;
		this.privacyType = privacyType;
		this.borderColor = borderColor;
		this.fillColor = fillColor;
		this.chunkIds = new HashSet<>(chunkIds);
	}

	public Zone(long id, String dimension, String name, String ownerUuid,
		ZoneShapeType shapeType, ZonePrivacyType privacyType, Color borderColor, Color fillColor, Set<Long> chunkIds)
		{ this(id, dimension, name, UUID.fromString(ownerUuid), shapeType, privacyType, borderColor, fillColor, chunkIds); }

	public Zone(long id, ZoneCreationData data, UUID ownerUuid)
	{
		this(id, data.dimension(), data.name(), ownerUuid, ZoneShapeType.valueOf(data.shapeType()), ZonePrivacyType.valueOf(data.privacyType()),
			Color.valueOf(data.borderColor()), Color.valueOf(data.fillColor()), data.chunkIds());
	}

	/* public Zone(ZoneSyncData data)
	{
		this(data.zoneId(), data.dimension(), data.name(), UUID.fromString(data.ownerUuid()), ZoneShapeType.valueOf(data.shapeType()), ZonePrivacyType.valueOf(data.privacyType()),
			Color.valueOf(data.borderColor()), Color.valueOf(data.fillColor()), data.chunkIds());
	} */

	public long getId() { return id; }
	public String getDimension() { return dimension; }
	public String getName() { return name; }
	public UUID getOwnerUuid() { return ownerUuid; }
	public ZoneShapeType getShapeType() { return shapeType; }
	public ZonePrivacyType getPrivacyType() { return privacyType; }
	public Color getBorderColor() { return borderColor; }
	public Color getFillColor() { return fillColor; }
	public Color getLabelColor() { return borderColor; }
	public Set<Long> getChunkIds() { return chunkIds; }

	public Zone setName(String name)
	{
		if (isValidName(name))
			this.name = name;

		return this;
	}

	public Zone setShapeType(ZoneShapeType shapeType)
	{
		this.shapeType = shapeType;
		return this;
	}

	public Zone setPrivacyType(ZonePrivacyType privacyType)
	{
		this.privacyType = privacyType;
		return this;
	}

	public Zone setBorderColor(Color borderColor)
	{
		this.borderColor = borderColor;
		return this;
	}

	public Zone setFillColor(Color fillColor)
	{
		this.fillColor = fillColor;
		return this;
	}

	public Zone addChunkId(long chunkId)
	{
		this.chunkIds.add(chunkId);
		return this;
	}

	public Zone removeChunkId(long chunkId)
	{
		this.chunkIds.remove(chunkId);
		return this;
	}

	public Zone addChunkIds(Set<Long> chunkIds)
	{
		this.chunkIds.addAll(chunkIds);
		return this;
	}

	public Zone removeChunkIds(Set<Long> chunkIds)
	{
		this.chunkIds.removeAll(chunkIds);
		return this;
	}

	public static boolean isValidName(String name)
	{
		String trimmedName = name.trim();

		if (trimmedName.isEmpty() || trimmedName.length() > NAME_MAX_LENGTH)
			return false;

		for (char c : trimmedName.toCharArray())
		{
			if (!Character.isLetterOrDigit(c) && !NAME_ALLOWED_PUNCTUATION.contains(c))
				return false;
		}

		return true;
	}

	public int getChunksArea() { return shapeType == ZoneShapeType.CHUNKS ? chunkIds.size() : 0; }

	public long getBlocksArea()
	{
		if (shapeType == ZoneShapeType.CHUNKS)
			return chunkIds.size() * 256;

		return 0;
	}

	public boolean hasChunkId(long chunkId) { return chunkIds.contains(chunkId); }

	public static Vector2i getChunkXZ(long chunkId) { return new Vector2i(ChunkPos.getX(chunkId), ChunkPos.getZ(chunkId)); }
	public static Vector2i getPointXZ(long point) { return new Vector2i((int)(point >> 32), (int)(point & 0xFFFFFFFFL)); }

	/* public static long getPointAsLong(int x, int y) { return ((long)x << 32) | (y & 0xFFFFFFFFL); }
	public static long getPointAsLong(Vector2i point) { return getPointAsLong(point.x, point.y); } */

	public Zone copy() { return new Zone(id, dimension, name, ownerUuid, shapeType, privacyType, borderColor, fillColor, new HashSet<>(chunkIds)); }
	
	public boolean isOwner(UUID playerUuid) { return privacyType == ZonePrivacyType.PUBLIC || ownerUuid == null || playerUuid.equals(ownerUuid); }
	public boolean isOwner() { return isOwner(ModClient.getPlayerUuid()); }
}