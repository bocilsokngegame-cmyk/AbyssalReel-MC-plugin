package com.abyssalreel.core;

import com.abyssalreel.commands.FishAdminCommand;
import com.abyssalreel.commands.FishCommand;
import com.abyssalreel.database.BufferedSyncTask;
import com.abyssalreel.database.DatabaseManager;
import com.abyssalreel.database.repository.JournalRepository;
import com.abyssalreel.database.repository.OverrideRepository;
import com.abyssalreel.database.repository.PlayerRepository;
import com.abyssalreel.database.repository.ShopRepository;
import com.abyssalreel.economy.TokenManager;
import com.abyssalreel.effects.FishEffectEngine;
import com.abyssalreel.fishing.AntiExploitListener;
import com.abyssalreel.fishing.FishingListener;
import com.abyssalreel.fishing.PlayerControlManager;
import com.abyssalreel.fishing.boss.MythicalBossManager;
import com.abyssalreel.fishing.minigame.MinigameSessionManager;
import com.abyssalreel.gui.GuiManager;
import com.abyssalreel.hooks.PlaceholderHook;
import com.abyssalreel.hooks.PlatformHookManager;
import com.abyssalreel.items.factory.AbyssalItemFactory;
import com.abyssalreel.items.factory.PDCKeys;
import com.abyssalreel.items.registry.BaitManager;
import com.abyssalreel.items.registry.EnchantManager;
import com.abyssalreel.items.registry.FishManager;
import com.abyssalreel.items.registry.LootTableEngine;
import com.abyssalreel.items.registry.RodManager;
import com.abyssalreel.shop.ShopManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;

/**
 * Main Paper plugin bootstrap for AbyssalReel.
 */
public final class AbyssalReelPlugin extends JavaPlugin {

    private ServiceRegistry services;
    private PluginSettings settings;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.settings = PluginSettings.fromConfig(getConfig());
        this.services = new ServiceRegistry();

        services.register(PluginSettings.class, settings);

        // Phase 1: Database, Buffered Sync & Platform Hooks
        DatabaseManager databaseManager = new DatabaseManager(getLogger(), settings, getDataFolder());
        try {
            databaseManager.initialize();
        } catch (SQLException ex) {
            getLogger().log(Level.SEVERE, "Could not initialize database; disabling AbyssalReel.", ex);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        services.register(DatabaseManager.class, databaseManager);

        PlayerRepository playerRepository = new PlayerRepository(databaseManager);
        JournalRepository journalRepository = new JournalRepository(databaseManager);
        ShopRepository shopRepository = new ShopRepository(databaseManager);
        OverrideRepository overrideRepository = new OverrideRepository(databaseManager);

        shopRepository.loadAllBlocking();
        overrideRepository.loadAllBlocking();

        services.register(PlayerRepository.class, playerRepository);
        services.register(JournalRepository.class, journalRepository);
        services.register(ShopRepository.class, shopRepository);
        services.register(OverrideRepository.class, overrideRepository);

        BufferedSyncTask syncTask = new BufferedSyncTask(this, playerRepository, journalRepository);
        syncTask.start(settings.flushIntervalSeconds());
        services.register(BufferedSyncTask.class, syncTask);

        PlatformHookManager hooks = new PlatformHookManager(getLogger(), settings);
        services.register(PlatformHookManager.class, hooks);

        // Phase 2: Item Models, Registries, Visual Effects, and PDC Item Factory
        PDCKeys pdcKeys = new PDCKeys(this);
        FishEffectEngine effectEngine = new FishEffectEngine(pdcKeys);
        RodManager rodManager = new RodManager(getLogger());
        BaitManager baitManager = new BaitManager();
        EnchantManager enchantManager = new EnchantManager(overrideRepository);
        FishManager fishManager = new FishManager(getLogger(), overrideRepository);
        LootTableEngine lootTableEngine = new LootTableEngine(fishManager, enchantManager);
        AbyssalItemFactory itemFactory = new AbyssalItemFactory(
                pdcKeys, rodManager, baitManager, enchantManager, fishManager
        );

        services.register(PDCKeys.class, pdcKeys);
        services.register(FishEffectEngine.class, effectEngine);
        services.register(RodManager.class, rodManager);
        services.register(BaitManager.class, baitManager);
        services.register(EnchantManager.class, enchantManager);
        services.register(FishManager.class, fishManager);
        services.register(LootTableEngine.class, lootTableEngine);
        services.register(AbyssalItemFactory.class, itemFactory);

        // Phase 3: Horizontal Stardew + Fisch Minigame Engine & Mobile Controls
        PlayerControlManager controlManager = new PlayerControlManager(playerRepository, hooks.floodgate());
        MinigameSessionManager sessionManager = new MinigameSessionManager(
                this,
                playerRepository,
                journalRepository,
                fishManager,
                enchantManager,
                itemFactory,
                effectEngine,
                controlManager
        );
        sessionManager.start();

        AntiExploitListener antiExploitListener = new AntiExploitListener(settings, sessionManager);
        FishingListener fishingListener = new FishingListener(
                pdcKeys,
                hooks,
                itemFactory,
                baitManager,
                enchantManager,
                lootTableEngine,
                effectEngine,
                controlManager,
                antiExploitListener,
                sessionManager
        );

        services.register(PlayerControlManager.class, controlManager);
        services.register(MinigameSessionManager.class, sessionManager);

        // Phase 4: 3D Mythical Sea Monster Renderer (<= 1 Chunk, 0 Damage)
        MythicalBossManager bossManager = new MythicalBossManager(this, sessionManager);
        bossManager.start();
        sessionManager.registerBossHook(bossManager);
        services.register(MythicalBossManager.class, bossManager);

        // Phase 5: Standalone Economy, Shop, Geyser-safe GUIs, PlaceholderAPI & Commands
        TokenManager tokenManager = new TokenManager(playerRepository);
        ShopManager shopManager = new ShopManager(
                shopRepository, tokenManager, itemFactory, rodManager, baitManager, enchantManager
        );
        GuiManager guiManager = new GuiManager(
                this, pdcKeys, hooks, playerRepository, journalRepository, shopRepository,
                overrideRepository, tokenManager, shopManager, itemFactory, rodManager,
                baitManager, enchantManager, fishManager, controlManager, bossManager
        );

        services.register(TokenManager.class, tokenManager);
        services.register(ShopManager.class, shopManager);
        services.register(GuiManager.class, guiManager);

        getServer().getPluginManager().registerEvents(
                new PlayerLifecycleListener(getLogger(), playerRepository, journalRepository, shopRepository, hooks.floodgate()),
                this
        );
        getServer().getPluginManager().registerEvents(effectEngine, this);
        getServer().getPluginManager().registerEvents(antiExploitListener, this);
        getServer().getPluginManager().registerEvents(fishingListener, this);
        getServer().getPluginManager().registerEvents(bossManager, this);
        getServer().getPluginManager().registerEvents(guiManager, this);

        PlaceholderHook.registerIfPresent(
                this, getLogger(), playerRepository, journalRepository, fishManager, tokenManager
        );

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(
                    "fish",
                    "AbyssalReel fishing menu, shop, journal, bait, and controls",
                    List.of("abyssalreel", "ar"),
                    new FishCommand(controlManager, guiManager, tokenManager, itemFactory, rodManager)
            );
            event.registrar().register(
                    "fishadmin",
                    "AbyssalReel live in-game admin management",
                    List.of("fa"),
                    new FishAdminCommand(
                            hooks, guiManager, shopManager, shopRepository, overrideRepository,
                            tokenManager, rodManager, baitManager, fishManager, enchantManager,
                            itemFactory, bossManager
                    )
            );
        });

        getLogger().info("AbyssalReel Phases 1-5 initialized cleanly.");
    }

    @Override
    public void onDisable() {
        if (services != null) {
            services.shutdownAll();
        }
        getLogger().info("AbyssalReel disabled cleanly.");
    }

    public ServiceRegistry services() {
        return services;
    }

    public PluginSettings settings() {
        return settings;
    }
}
