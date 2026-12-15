package com.immorrtalz.bordersonxaeromap.common;

import java.util.Set;

public record ZoneCreationData(
	long zoneId,
	String dimension,
	String name,
	String shapeType,
	String privacyType,
	String borderColor,
	String fillColor,
	Set<Long> chunkIds) {}