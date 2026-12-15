package com.immorrtalz.bordersonxaeromap.events;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record C2SZoneDeletionRequestedEventData(long zoneId) implements CustomPacketPayload
{
	public static final CustomPacketPayload.Type<C2SZoneDeletionRequestedEventData> TYPE = PayloadTypes.of("c2s_zone_deletion_requested_event_data");

	public static final StreamCodec<ByteBuf, C2SZoneDeletionRequestedEventData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_LONG,
		C2SZoneDeletionRequestedEventData::zoneId,
		C2SZoneDeletionRequestedEventData::new);
	
	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}