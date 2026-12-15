package com.immorrtalz.bordersonxaeromap.common;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.joml.Vector2i;

import com.immorrtalz.bordersonxaeromap.common.ColorTools.Color;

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
	private final Set<Long> chunkIds;
	//private final List<List<Long>> vectorParts; // VECTOR only: each inner list is one ordered, closed polygon part in true perimeter order (can be concave)

	public static final int NAME_MAX_LENGTH = 64;
	public static final String NAME_ALLOWED_PUNCTUATION = " -+='\"`_.,:;!?()[]{}<>@#$%^&*~\\|/";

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

	public Zone(long id, String dimension, String name, String ownerUuid, ZoneShapeType shapeType, ZonePrivacyType privacyType,
		Color borderColor, Color fillColor, Set<Long> chunkIds)
	{
		this(id, dimension, name, UUID.fromString(ownerUuid), shapeType, privacyType, borderColor, fillColor, chunkIds);
	}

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
	/* public List<List<Long>> getVectorParts() { return vectorParts; } */

	public Zone setName(String name)
	{
		if (isValidName(name))
			this.name = name;

		return this;
	}

	public static boolean isValidName(String name)
	{
		if (name.length() > NAME_MAX_LENGTH) return false;

		for (char c : name.toCharArray())
		{
			if (!Character.isLetterOrDigit(c) && !NAME_ALLOWED_PUNCTUATION.contains(String.valueOf(c)))
				return false;
		}

		return true;
	}

	public Zone setShapeType(ZoneShapeType shapeType)
	{
		//Get all chunks' corners as points if changing from CHUNKS to VECTOR, and vice versa, get all points' chunks as chunks
		/* if (this.shapeType != shapeType)
		{
			// get all outer points of chunks as a single vector part if changing from CHUNKS to VECTOR
			if (this.shapeType == ZoneShapeType.CHUNKS && shapeType == ZoneShapeType.VECTOR)
			{
				Set<Long> newPoints = chunkIds.stream()
					.flatMap(chunkId ->
					{
						Vector2i chunkXZ = Zone.getChunkXZ(chunkId);

						return Set.of(
							Zone.getPointAsLong(new Vector2i(chunkXZ.x() << 4, chunkXZ.y() << 4)),
							Zone.getPointAsLong(new Vector2i((chunkXZ.x() << 4) + 15, chunkXZ.y() << 4)),
							Zone.getPointAsLong(new Vector2i((chunkXZ.x() << 4) + 15, (chunkXZ.y() << 4) + 15)),
							Zone.getPointAsLong(new Vector2i(chunkXZ.x() << 4, (chunkXZ.y() << 4) + 15))
						).stream();
					})
					.collect(Collectors.toSet());

				// NOTE: chunks carry no inherent point order, so this falls back to sorting by angle
				// around the centroid to approximate a perimeter - only correct for a CONVEX outline.
				// Player-drawn vector parts never go through this path, so they keep their true
				// click-order perimeter and are free to be concave.
				vectorParts.clear();
				vectorParts.add(sortPointsByAngle(newPoints));

				chunkIds.clear();
			}
			// assume a chunk belongs to a zone only if all its corners are in some vector part if changing from VECTOR to CHUNKS
			else if (this.shapeType == ZoneShapeType.VECTOR && shapeType == ZoneShapeType.CHUNKS)
			{
				Set<Long> allPoints = vectorParts.stream().flatMap(List::stream).collect(Collectors.toSet());

				Set<Long> newChunks = allPoints.stream()
					.map(Zone::getPointXZ)
					.collect(Collectors.groupingBy(point -> new ChunkPos(point.x() >> 4, point.y() >> 4)))
					.entrySet().stream()
					.filter(entry -> entry.getValue().size() == 4) // Only keep chunks that have all 4 corners in some vector part
					.map(entry -> ChunkPos.asLong(entry.getKey().x, entry.getKey().z))
					.collect(Collectors.toSet());

				chunkIds.clear();
				chunkIds.addAll(newChunks);

				vectorParts.clear();
			}
		} */

		this.shapeType = shapeType;
		return this;
	}

	/* private static List<Long> sortPointsByAngle(Set<Long> points)
	{
		List<Vector2i> ordered = points.stream().map(Zone::getPointXZ).collect(Collectors.toCollection(ArrayList::new));

		double meanX = 0, meanZ = 0;
		for (Vector2i p : ordered) { meanX += p.x(); meanZ += p.y(); }
		meanX /= ordered.size(); meanZ /= ordered.size();

		final double cx = meanX, cz = meanZ;
		ordered.sort(Comparator.comparingDouble(p -> Math.atan2(p.y() - cz, p.x() - cx)));

		return ordered.stream().map(Zone::getPointAsLong).toList();
	} */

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

	/* public Zone setVectorParts(List<List<Long>> vectorParts)
	{
		this.vectorParts.clear();
		this.vectorParts.addAll(vectorParts);
		return this;
	}

	public Zone addVectorPart(List<Long> part)
	{
		this.vectorParts.add(new ArrayList<>(part));
		return this;
	}

	public Zone removeVectorPart(int index)
	{
		if (index >= 0 && index < vectorParts.size()) vectorParts.remove(index);
		return this;
	} */

	public int getChunksArea() { return shapeType == ZoneShapeType.CHUNKS ? chunkIds.size() : 0; }

	public long getBlocksArea()
	{
		if (shapeType == ZoneShapeType.CHUNKS)
			return chunkIds.size() * 256;

		long totalArea = 0;

		/* for (List<Long> part : vectorParts)
		{
			// Shoelace formula
			List<Vector2i> vertices = part.stream().map(Zone::getPointXZ).toList();

			int n = vertices.size();
			if (n < 3) continue;

			long areaSum = 0;

			for (int i = 0; i < n; i++)
			{
				Vector2i current = vertices.get(i);
				Vector2i next = vertices.get((i + 1) % n); // Use the first point as next for the last one

				// Cast to long prevents overflow for large coordinates
				areaSum += (long) current.x * next.y;
				areaSum -= (long) next.x * current.y;
			}

			totalArea += Math.abs(areaSum) / 2;
		} */

		return totalArea;
	}

	public boolean hasChunkId(long chunkId) { return chunkIds.contains(chunkId); }

	public static Vector2i getChunkXZ(long chunkId) { return new Vector2i(ChunkPos.getX(chunkId), ChunkPos.getZ(chunkId)); }
	public static Vector2i getPointXZ(long point) { return new Vector2i((int)(point >> 32), (int)(point & 0xFFFFFFFFL)); }

	public static long getPointAsLong(int x, int y) { return ((long)x << 32) | (y & 0xFFFFFFFFL); }
	public static long getPointAsLong(Vector2i point) { return getPointAsLong(point.x, point.y); }

	public Zone copy()
	{
		Zone copy = new Zone(id, dimension, name, ownerUuid, shapeType, privacyType, borderColor, fillColor, new HashSet<>(chunkIds));
		/* vectorParts.forEach(part -> copy.vectorParts.add(new ArrayList<>(part))); */
		return copy;
	}
}