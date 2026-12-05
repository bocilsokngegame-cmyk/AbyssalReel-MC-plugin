package com.abyssalreel.database;

import com.abyssalreel.core.PluginSettings;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages the HikariCP connection pool and dedicated async database executor.
 */
public final class DatabaseManager implements AutoCloseable {

    private final Logger logger;
    private final PluginSettings settings;
    private final File dataFolder;
    private final ExecutorService dbExecutor;
    private HikariDataSource dataSource;

    public DatabaseManager(Logger logger, PluginSettings settings, File dataFolder) {
        this.logger = logger;
        this.settings = settings;
        this.dataFolder = dataFolder;
        // Single-threaded FIFO executor prevents out-of-order async flushes and quit/rejoin races
        this.dbExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "AbyssalReel-DB");
            t.setDaemon(true);
            return t;
        });
    }

    public void initialize() throws SQLException {
        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            throw new IllegalStateException("Failed to create plugin data folder: " + dataFolder.getAbsolutePath());
        }

        HikariConfig config = new HikariConfig();
        config.setPoolName("AbyssalReel-Pool");

        if (settings.databaseType() == DatabaseType.MYSQL) {
            String jdbcUrl = String.format(
                    "jdbc:mysql://%s:%d/%s?useSSL=%s&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=utf8&serverTimezone=UTC",
                    settings.mysqlHost(),
                    settings.mysqlPort(),
                    settings.mysqlDatabase(),
                    settings.mysqlUseSsl()
            );
            config.setJdbcUrl(jdbcUrl);
            config.setUsername(settings.mysqlUsername());
            config.setPassword(settings.mysqlPassword());
            config.setMaximumPoolSize(settings.mysqlPoolSize());
            config.setMinimumIdle(Math.min(2, settings.mysqlPoolSize()));
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        } else {
            File dbFile = new File(dataFolder, settings.sqliteFile());
            config.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            config.setDriverClassName("org.sqlite.JDBC");
            config.setMaximumPoolSize(1);
            config.setMinimumIdle(1);
            config.setConnectionTimeout(10_000L);
            config.setConnectionInitSql("PRAGMA busy_timeout=5000; PRAGMA synchronous=NORMAL; PRAGMA foreign_keys=ON;");
        }

        this.dataSource = new HikariDataSource(config);

        if (settings.databaseType() == DatabaseType.SQLITE) {
            configureSqlitePragmas();
        }

        new SchemaMigrator(settings.databaseType(), logger).migrate(this);
        logger.info("Database initialized using " + settings.databaseType() + ".");
    }

    private void configureSqlitePragmas() throws SQLException {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode=WAL;");
            stmt.execute("PRAGMA synchronous=NORMAL;");
            stmt.execute("PRAGMA busy_timeout=5000;");
            stmt.execute("PRAGMA foreign_keys=ON;");
        }
    }

    public Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            throw new SQLException("Database connection pool is not initialized or already closed.");
        }
        return dataSource.getConnection();
    }

    public DatabaseType databaseType() {
        return settings.databaseType();
    }

    public <T> CompletableFuture<T> supplyAsync(SqlSupplier<T> supplier) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = getConnection()) {
                return supplier.get(conn);
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Async database query failed", ex);
                throw new RuntimeException(ex);
            }
        }, dbExecutor);
    }

    public CompletableFuture<Void> runAsync(SqlConsumer consumer) {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = getConnection()) {
                consumer.accept(conn);
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Async database update failed", ex);
                throw new RuntimeException(ex);
            }
        }, dbExecutor);
    }

    public void runBlocking(SqlConsumer consumer) {
        try (Connection conn = getConnection()) {
            consumer.accept(conn);
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Blocking database operation failed", ex);
        }
    }

    @Override
    public void close() {
        dbExecutor.shutdown();
        try {
            if (!dbExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                dbExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            dbExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @FunctionalInterface
    public interface SqlSupplier<T> {
        T get(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlConsumer {
        void accept(Connection connection) throws SQLException;
    }
}
