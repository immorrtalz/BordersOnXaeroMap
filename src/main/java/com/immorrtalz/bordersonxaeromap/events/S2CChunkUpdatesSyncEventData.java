package com.immorrtalz.bordersonxaeromap.events;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record S2CChunkUpdatesSyncEventData(String chunkUpdatesJson) implements CustomPacketPayload
{
	public static final CustomPacketPayload.Type<S2CChunkUpdatesSyncEventData> TYPE = PayloadTypes.of("s2c_chunk_updates_sync_event_data");

	public static final StreamCodec<ByteBuf, S2CChunkUpdatesSyncEventData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8,
		S2CChunkUpdatesSyncEventData::chunkUpdatesJson,
		S2CChunkUpdatesSyncEventData::new);
	
	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}