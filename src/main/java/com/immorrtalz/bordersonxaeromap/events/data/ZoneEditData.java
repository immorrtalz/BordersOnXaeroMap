package com.immorrtalz.bordersonxaeromap.events.data;

public record ZoneEditData(
	long zoneId,
	String name,
	String shapeType,
	String privacyType,
	String borderColor,
	String fillColor) {}