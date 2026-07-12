package de.htwsaar.stl.questplugin;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.minecraft.commands.OpenQuestsMenuCommand;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public final class QuestPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        System.setProperty("org.jooq.no-logo", "true");

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(
                "de.htwsaar.stl.questplugin");

        Flyway flyway = ctx.getBean(Flyway.class);
        flyway.migrate();

        EventBus eventBus = ctx.getBean(EventBus.class);

        registerCommands(eventBus);

        Bukkit.getLogger().info("[Quest Plugin] Enabled!");
    }

    private void registerCommands(EventBus eventBus) {
        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> commands.registrar().register(new OpenQuestsMenuCommand(eventBus).createCommand()));
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        Bukkit.getLogger().info("[Quest Plugin] Disabled!");
    }
}
