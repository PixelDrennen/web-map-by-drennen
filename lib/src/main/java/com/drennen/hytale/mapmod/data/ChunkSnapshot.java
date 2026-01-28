package com.drennen.hytale.mapmod.data;

public final class ChunkSnapshot {

	public final String worldId;
	public final int chunkX;
	public final int chunkZ;
	public final long timestamp;

	public ChunkSnapshot(String worldId, int chunkX, int chunkZ, long timestamp) {
		this.worldId = worldId;
		this.chunkX = chunkX;
		this.chunkZ = chunkZ;
		this.timestamp = timestamp;
	}
}
