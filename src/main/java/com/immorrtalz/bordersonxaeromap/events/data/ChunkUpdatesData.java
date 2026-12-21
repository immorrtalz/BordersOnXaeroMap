package com.immorrtalz.bordersonxaeromap.events.data;

import java.util.Set;

import com.immorrtalz.bordersonxaeromap.common.PendingChunkUpdate;

public record ChunkUpdatesData(Set<PendingChunkUpdate> chunkUpdates) {}