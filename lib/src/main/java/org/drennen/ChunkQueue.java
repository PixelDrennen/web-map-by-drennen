package org.drennen;

import java.util.Collection;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import com.drennen.hytale.mapmod.data.ChunkSnapshot;

public final class ChunkQueue {

	private final BlockingQueue<ChunkSnapshot> queue;

	public ChunkQueue(int capacity) {
		this.queue = new ArrayBlockingQueue<>(capacity);
	}

	public boolean enqueue(ChunkSnapshot snapshot) {
		return queue.offer(snapshot);
	}

	public int drainTo(Collection<? super ChunkSnapshot> out, int maxElements) {
		return queue.drainTo(out, maxElements);
	}

	public int size() {
		return queue.size();
	}
}
