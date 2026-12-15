package com.immorrtalz.bordersonxaeromap.events;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record C2SZoneEditRequestedEventData(String zoneJson) implements CustomPacketPayload
{
	public static final CustomPacketPayload.Type<C2SZoneEditRequestedEventData> TYPE = PayloadTypes.of("c2s_zone_edit_requested_event_data");

	public static final StreamCodec<ByteBuf, C2SZoneEditRequestedEventData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8,
		C2SZoneEditRequestedEventData::zoneJson,
		C2SZoneEditRequestedEventData::new);
	
	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}