package com.immorrtalz.bordersonxaeromap.events;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record C2SChunkUpdatesRequestedEventData(String chunkUpdatesJson) implements CustomPacketPayload
{
	public static final CustomPacketPayload.Type<C2SChunkUpdatesRequestedEventData> TYPE = PayloadTypes.of("c2s_chunk_updates_requested_event_data");

	public static final StreamCodec<ByteBuf, C2SChunkUpdatesRequestedEventData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8,
		C2SChunkUpdatesRequestedEventData::chunkUpdatesJson,
		C2SChunkUpdatesRequestedEventData::new);
	
	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}