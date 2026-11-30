package com.abyssalreel.database;

import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Periodically flushes dirty buffered player & bestiary records off the main thread.
 */
public final class BufferedSyncTask implements AutoCloseable {

    private final Plugin plugin;
    private final PlayerRepository playerRepository;
    private final JournalRepository journalRepository;
    private ScheduledTask task;

    public BufferedSyncTask(
            Plugin plugin,
            PlayerRepository playerRepository,
            JournalRepository journalRepository
    ) {
        this.plugin = plugin;
        this.playerRepository = playerRepository;
        this.journalRepository = journalRepository;
    }

    public void start(int intervalSeconds) {
        long interval = Math.max(5, intervalSeconds);
        this.task = plugin.getServer().getAsyncScheduler().runAtFixedRate(
                plugin,
                scheduled -> flushAsync(),
                interval,
                interval,
                TimeUnit.SECONDS
        );
    }

    public void flushAsync() {
        playerRepository.flushDirtyAsync().exceptionally(ex -> {
            plugin.getLogger().log(Level.WARNING, "Failed buffered player flush", ex);
            return null;
        });
        journalRepository.flushDirtyAsync().exceptionally(ex -> {
            plugin.getLogger().log(Level.WARNING, "Failed buffered journal flush", ex);
            return null;
        });
    }

    @Override
    public void close() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        playerRepository.flushAllBlocking();
        journalRepository.flushAllBlocking();
    }
}
