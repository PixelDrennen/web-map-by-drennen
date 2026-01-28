package com.drennen.hytale.mapmod.workers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.drennen.ChunkQueue;
import com.drennen.hytale.mapmod.data.ChunkSnapshot;

public final class ChunkWriterWorker implements Runnable {

	private final ChunkQueue queue;
	private final Path outputDir;
	private final int batchSize;
	private final long intervalMillis;
	private final long maxAgeMillis;
	private volatile boolean running = true;

	public ChunkWriterWorker(ChunkQueue queue,
			Path outputDir,
			int batchSize,
			long intervalMillis,
			long maxAgeMillis) {
		this.queue = queue;
		this.outputDir = outputDir;
		this.batchSize = batchSize;
		this.intervalMillis = intervalMillis;
		this.maxAgeMillis = maxAgeMillis;
	}

	public void stop() {
		running = false;
	}

	@Override
	public void run() {
		List<ChunkSnapshot> buffer = new ArrayList<>(batchSize);

		try {
			Files.createDirectories(outputDir);
		} catch (IOException ignored) {
		}

		while (running) {
			try {
				buffer.clear();
				queue.drainTo(buffer, batchSize);

				if (!buffer.isEmpty()) {
					for (ChunkSnapshot snapshot : buffer) {
						writeSnapshot(snapshot);
					}
				}

				Thread.sleep(intervalMillis);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				running = false;
			}
		}
	}

	private void writeSnapshot(ChunkSnapshot snapshot) {
		try {
			Path worldDir = outputDir.resolve(snapshot.worldId);
			Files.createDirectories(worldDir);

			String fileName = snapshot.chunkX + "_" + snapshot.chunkZ + ".json";
			Path file = worldDir.resolve(fileName);

			long nowTs = snapshot.timestamp;

			if (Files.exists(file)) {
				long existingTs = readTimestamp(file);
				if (existingTs > 0 && existingTs + maxAgeMillis > nowTs) {
					return;
				}
			}

			String json = buildJson(snapshot);
			Files.write(
					file,
					json.getBytes(StandardCharsets.UTF_8),
					java.nio.file.StandardOpenOption.CREATE,
					java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);
		} catch (IOException ignored) {
		}
	}

	private long readTimestamp(Path file) {
		try {
			String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
			int idx = content.indexOf("\"timestamp\":");
			if (idx == -1) {
				return 0L;
			}
			int start = idx + "\"timestamp\":".length();
			int end = start;
			int len = content.length();
			while (end < len) {
				char c = content.charAt(end);
				if (c >= '0' && c <= '9') {
					end++;
				} else {
					break;
				}
			}
			String number = content.substring(start, end).trim();
			if (number.isEmpty()) {
				return 0L;
			}
			return Long.parseLong(number);
		} catch (Exception e) {
			return 0L;
		}
	}

	private String buildJson(ChunkSnapshot snapshot) {
		StringBuilder sb = new StringBuilder(128);
		sb.append('{');
		sb.append("\"worldId\":\"").append(escape(snapshot.worldId)).append('"');
		sb.append(',');
		sb.append("\"chunkX\":").append(snapshot.chunkX);
		sb.append(',');
		sb.append("\"chunkZ\":").append(snapshot.chunkZ);
		sb.append(',');
		sb.append("\"timestamp\":").append(snapshot.timestamp);
		sb.append('}');
		return sb.toString();
	}

	private String escape(String in) {
		StringBuilder sb = new StringBuilder(in.length() + 8);
		for (int i = 0; i < in.length(); i++) {
			char c = in.charAt(i);
			if (c == '\\' || c == '\"') {
				sb.append('\\').append(c);
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}
}
