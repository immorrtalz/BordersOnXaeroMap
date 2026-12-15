package com.immorrtalz.bordersonxaeromap.common;

import javax.annotation.Nullable;

public class PendingChunkUpdate
{
	public final long chunkId;
	public final @Nullable Long oldZoneId;
	public final @Nullable Long newZoneId;

	public PendingChunkUpdate(long chunkId, @Nullable Long oldZoneId, @Nullable Long newZoneId)
	{
		this.chunkId = chunkId;
		this.oldZoneId = oldZoneId;
		this.newZoneId = newZoneId;
	}
}