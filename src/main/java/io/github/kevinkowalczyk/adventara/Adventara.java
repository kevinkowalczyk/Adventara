package io.github.kevinkowalczyk.adventara;

import io.github.kevinkowalczyk.adventara.blocktracker.bukkit.LoadedChunkInitializer;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandHolder;
import io.github.kevinkowalczyk.adventara.npc.bukkit.listener.NpcSpawner;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterDefinitionRegistrar;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionCleanupMode;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.InputStream;
import java.net.URL;
import java.util.List;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.flywaydb.core.Flyway;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public final class Adventara extends JavaPlugin {

    private AnnotationConfigApplicationContext ctx;

    @Override
    public void onLoad() {
        System.setProperty("org.jooq.no-logo", "true");
        System.setProperty("org.jooq.no-tips", "true");
    }

    @Override
    public void onEnable() {
        // Plugin startup logic
        ClassLoader originalContextLoader = Thread.currentThread().getContextClassLoader();
        ClassLoader combinedLoader = getCombinedLoader();

        try {
            // set class loader to CombinedLoader for Spring initialization
            Thread.currentThread().setContextClassLoader(combinedLoader);

            ctx = new AnnotationConfigApplicationContext();

            ctx.getBeanFactory().registerSingleton("javaPlugin", this);

            ctx.setClassLoader(combinedLoader);
            ctx.scan("io.github.kevinkowalczyk.adventara");

            // Configuration must be available while Spring creates the
            // definition catalogue during context refresh.
            saveDefaultConfig();
            ctx.refresh();

            // 0 - Migrate Database
            Flyway flyway = ctx.getBean(Flyway.class);
            flyway.migrate();

            getLogger().info("Database migration completed");

            // Register YAML quest keys before player data can reference them.
            String configuredMode = this.getConfig()
                    .getString("orphaned-quest-data.mode", "KEEP");

            QuestDefinitionCleanupMode mode =
                    QuestDefinitionCleanupMode.fromConfigValue(configuredMode);

            ctx.getBean(QuestDefinitionSynchronizer.class).synchronize(mode);
            ctx.getBean(EncounterDefinitionRegistrar.class).registerDefinitions();

            // 1 - Track chunks that were already loaded before this plugin was enabled
            ctx.getBean(LoadedChunkInitializer.class).initialize();

            // 2 - Load all Listeners
            registerListener();
            kickPlayersWithoutLoadedData();
            ctx.getBean(NpcSpawner.class).initialize();

            // 3 - Load all Commands
            registerCommands();

        } catch (Exception e) {

            getLogger().log(Level.SEVERE, "Plugin couldn't be initialized", e);

            getServer().getPluginManager().disablePlugin(this);

        } finally {
            // change class loader back to original loader
            Thread.currentThread().setContextClassLoader(originalContextLoader);
        }
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        if (ctx != null) {
            ctx.close();
        }
    }

    /**
     * Player data is loaded during pre-login only. Players who are already online when the plugin
     * starts (e.g. after {@code /reload}) never went through it and would play without data.
     */
    private void kickPlayersWithoutLoadedData() {
        // Copy: kicking removes players from the live collection.
        var online = List.copyOf(Bukkit.getOnlinePlayers());
        if (online.isEmpty()) {
            return;
        }
        getLogger().warning("Adventara does not support being enabled while players are online; "
                + "kicking " + online.size() + " player(s) so their data loads on reconnect");
        Component message = Component.text("Adventara was restarted. Please reconnect.");
        online.forEach(player -> player.kick(message));
    }

    private void registerListener() {
        ctx.getBeansOfType(Listener.class).values()
                .forEach(listener -> Bukkit.getPluginManager().registerEvents(listener, this));
    }

    private void registerCommands() {
        ctx.getBeansOfType(CommandHolder.class).values()
                .forEach(cmd -> this.getLifecycleManager()
                        .registerEventHandler(LifecycleEvents.COMMANDS, event -> {
                            event.registrar().register(cmd.createCommand(), cmd.aliases());
                        })
                );
    }

    private @NonNull ClassLoader getCombinedLoader() {
        ClassLoader pluginClassLoader = this.getClassLoader();
        ClassLoader serverClassLoader = JavaPlugin.class.getClassLoader();

        ClassLoader combinedLoader = new ClassLoader(pluginClassLoader) {
            @Override
            public URL getResource(String name) {
                URL url = super.getResource(name);
                return (url != null) ? url : serverClassLoader.getResource(name);
            }

            @Override
            public InputStream getResourceAsStream(String name) {
                InputStream is = super.getResourceAsStream(name);
                return (is != null) ? is : serverClassLoader.getResourceAsStream(name);
            }
        };
        return combinedLoader;
    }
}
