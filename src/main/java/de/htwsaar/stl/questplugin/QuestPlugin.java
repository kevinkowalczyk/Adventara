package de.htwsaar.stl.questplugin;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.config.AppConfig;
import de.htwsaar.stl.questplugin.minecraft.commands.OpenQuestsMenuCommand;
import de.htwsaar.stl.questplugin.minecraft.commands.QuestStatusCommand;
import de.htwsaar.stl.questplugin.minecraft.eventlistener.PlayerJoin;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public final class QuestPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        // Plugin startup logic
        ClassLoader pluginClassLoader = this.getClassLoader();
        Thread.currentThread().setContextClassLoader(pluginClassLoader);

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.setClassLoader(pluginClassLoader);
        ctx.register(AppConfig.class);
        ctx.scan("de.htwsaar.stl.questplugin");
        ctx.refresh();

        EventBus eventBus = ctx.getBean(EventBus.class);
        Flyway flyway = ctx.getBean(Flyway.class);

        registerCommands(eventBus);
        registerListener(eventBus);

        flyway.migrate();
    }

    private void registerCommands(EventBus eventBus) {
        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            commands.registrar().register(new OpenQuestsMenuCommand(eventBus).createCommand());
            commands.registrar().register(new QuestStatusCommand(eventBus).createCommand());
        });
    }

    private void registerListener(EventBus eventBus) {
        getServer().getPluginManager().registerEvents(new PlayerJoin(eventBus), this);
    }


    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}