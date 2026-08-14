package de.htwsaar.stl.questplugin;

import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.flywaydb.core.Flyway;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.io.InputStream;
import java.net.URL;

public final class QuestPlugin extends JavaPlugin {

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

            // dont show jooq logo or tips
            System.setProperty("-Dorg.jooq.no-logo", "true");
            System.setProperty("-Dorg.jooq.no-tips", "true");

            ctx = new AnnotationConfigApplicationContext();

            ctx.getBeanFactory().registerSingleton("javaPlugin", this);

            ctx.setClassLoader(combinedLoader);
            ctx.scan("de.htwsaar.stl.questplugin");
            ctx.refresh();

            Flyway flyway = ctx.getBean(Flyway.class);
            flyway.migrate();

            getLogger().info("Database migration completed");

            // 1 - Load all Listeners
            registerListener();

            // 2 - Load all Commands
            registerCommands();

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

    private void registerListener() {
        ctx.getBeansOfType(Listener.class).values()
                .forEach(listener -> Bukkit.getPluginManager().registerEvents(listener, this));
    }

    private void registerCommands() {
        ctx.getBeansOfType(CommandHolder.class).values()
                .forEach(cmd -> this.getLifecycleManager()
                        .registerEventHandler(LifecycleEvents.COMMANDS, event -> {
                            event.registrar().register(cmd.createCommand());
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