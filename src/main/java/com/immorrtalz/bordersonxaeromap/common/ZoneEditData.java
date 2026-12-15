package com.immorrtalz.bordersonxaeromap.common;

public record ZoneEditData(
	long zoneId,
	String name,
	String shapeType,
	String privacyType,
	String borderColor,
	String fillColor) {}