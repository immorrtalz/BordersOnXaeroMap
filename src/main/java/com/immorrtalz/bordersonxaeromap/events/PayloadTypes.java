package com.immorrtalz.bordersonxaeromap.events;

import com.immorrtalz.bordersonxaeromap.BordersOnXaeroMap;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class PayloadTypes
{
	private PayloadTypes() {}

	public static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> of(String name)
		{ return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(BordersOnXaeroMap.MODID, name)); }
}