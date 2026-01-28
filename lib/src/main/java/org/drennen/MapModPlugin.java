package org.drennen;

import com.drennen.hytale.mapmod.web.WebMapHttpServer;
import com.drennen.hytale.mapmod.workers.ChunkWriterWorker;
import com.drennen.hytale.mapmod.data.ChunkSnapshot;
import com.drennen.hytale.mapmod.commands.MapModTestCommand;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

import javax.annotation.Nonnull;
import java.nio.file.Path;
import java.time.Duration;

public final class MapModPlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static MapModPlugin instance;

    private ChunkQueue chunkQueue;
    private ChunkWriterWorker chunkWriter;
    private Thread chunkWriterThread;
    private WebMapHttpServer webServer;

    public MapModPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
    }

    public static MapModPlugin getInstance() {
        return instance;
    }

    @Override
    protected void setup() {
        LOGGER.atInfo().log("[MapMod] setup()");

        chunkQueue = new ChunkQueue(1024);

        // Register /mapmodtest command so we can trigger the pipeline from in-game
        getCommandRegistry().registerCommand(new MapModTestCommand(this));
    }

    @Override
    protected void start() {
        LOGGER.atInfo().log("[MapMod] start()");

        if (chunkQueue == null) {
            chunkQueue = new ChunkQueue(1024);
        }

        Path outputDir = Path.of("mods", "WebMap", "chunks");
        int batchSize = 64;
        long intervalMillis = 2000L;
        long maxAgeMillis = Duration.ofHours(6).toMillis();

        chunkWriter = new ChunkWriterWorker(
                chunkQueue,
                outputDir,
                batchSize,
                intervalMillis,
                maxAgeMillis);

        chunkWriterThread = new Thread(chunkWriter, "MapMod-ChunkWriter");
        chunkWriterThread.setDaemon(true);
        chunkWriterThread.start();

        try {
            webServer = new WebMapHttpServer(outputDir);
            webServer.start(8123);
            LOGGER.atInfo().log("[MapMod] web server started on port 8123");
        } catch (Exception e) {
            LOGGER.atSevere().log("[MapMod] failed to start web server", e);
        }

        LOGGER.atInfo().log("[MapMod] chunk writer started");
    }

    @Override
    protected void shutdown() {
        LOGGER.atInfo().log("[MapMod] shutdown()");

        if (webServer != null) {
            try {
                webServer.stop();
            } catch (Exception ignored) {
            }
            webServer = null;
        }

        if (chunkWriter != null) {
            chunkWriter.stop();
        }

        if (chunkWriterThread != null && chunkWriterThread.isAlive()) {
            try {
                chunkWriterThread.join(3000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        chunkWriter = null;
        chunkWriterThread = null;
        chunkQueue = null;

        LOGGER.atInfo().log("[MapMod] shutdown complete");
    }

    public boolean enqueueChunk(String worldId, int chunkX, int chunkZ, long timestamp) {
        if (chunkQueue == null) {
            return false;
        }
        return chunkQueue.enqueue(new ChunkSnapshot(worldId, chunkX, chunkZ, timestamp));
    }
}
