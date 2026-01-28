package com.drennen.hytale.mapmod.commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import org.drennen.MapModPlugin;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;

public final class MapModTestCommand extends AbstractCommand {

	private final MapModPlugin plugin;

	public MapModTestCommand(MapModPlugin plugin) {
		super("mapmodtest", "Enqueue test chunks for MapMod");
		this.plugin = plugin;
		addAliases("mmaptest");
	}

	@Override
	protected boolean canGeneratePermission() {
		// Allow anyone to run it in your dev world
		return false;
	}

	@Override
	@Nullable
	protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
		long now = System.currentTimeMillis();
		int enqueued = 0;

		// Simple 5x5 grid of chunks around (0,0) in a fake world ID
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				if (plugin.enqueueChunk("testworld", x, z, now)) {
					enqueued++;
				}
			}
		}

		context.sender().sendMessage(
				Message.raw("[MapMod] Enqueued " + enqueued +
						" test chunks. Open http://localhost:8123/chunks in a browser."));

		return CompletableFuture.completedFuture(null);
	}
}
