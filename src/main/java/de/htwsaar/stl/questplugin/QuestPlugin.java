package de.htwsaar.stl.questplugin;

import de.htwsaar.stl.questplugin.config.AppConfig;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import de.htwsaar.stl.questplugin.minecraft.eventlistener.logic.QuestProgressAutosaveTask;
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
            ctx.register(AppConfig.class);
            ctx.scan("de.htwsaar.stl.questplugin");
            ctx.refresh();

            Flyway flyway = ctx.getBean(Flyway.class);
            flyway.migrate();

            // 1 - Load all Listeners
            ctx.getBeansOfType(Listener.class).values()
                    .forEach(listener -> Bukkit.getPluginManager().registerEvents(listener, this));

            // 2 - Load all Commands
            ctx.getBeansOfType(CommandHolder.class).values()
                    .forEach(cmd -> this.getLifecycleManager()
                            .registerEventHandler(LifecycleEvents.COMMANDS, event -> {
                                event.registrar().register(cmd.createCommand());
                            })
                    );

            // 3 - Start task to save Player progress to Database every 5 minutes
            ctx.getBean(QuestProgressAutosaveTask.class).start();


        } finally {
            // change class loader back to original loader
            Thread.currentThread().setContextClassLoader(originalContextLoader);
        }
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

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        if (ctx != null) {
            ctx.getBean(QuestProgressAutosaveTask.class).saveAll();
            ctx.close();
        }
    }
}