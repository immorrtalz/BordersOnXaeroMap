package com.immorrtalz.bordersonxaeromap.events;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record C2SZoneCreationRequestedEventData(String zoneJson) implements CustomPacketPayload
{
	public static final CustomPacketPayload.Type<C2SZoneCreationRequestedEventData> TYPE = PayloadTypes.of("c2s_zone_creation_requested_event_data");

	public static final StreamCodec<ByteBuf, C2SZoneCreationRequestedEventData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8,
		C2SZoneCreationRequestedEventData::zoneJson,
		C2SZoneCreationRequestedEventData::new);
	
	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}