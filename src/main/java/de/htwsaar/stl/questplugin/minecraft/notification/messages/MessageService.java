package de.htwsaar.stl.questplugin.minecraft.notification.messages;

import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class MessageService {

    private final YamlConfiguration config = new YamlConfiguration();

    public MessageService(JavaPlugin plugin) {

        plugin.getDataFolder().mkdirs();

        File file = new File(plugin.getDataFolder(), "messages.yml");

        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        try {
            config.load(file);
            loadBundledDefaults(plugin);
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException("Could not load messages.yml", e);
        }
    }

    private void loadBundledDefaults(JavaPlugin plugin) throws IOException {
        try (InputStream input = plugin.getResource("messages.yml")) {
            if (input == null) {
                return;
            }

            try (InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                config.setDefaults(YamlConfiguration.loadConfiguration(reader));
            }
        }
    }

    public Component getMessage(final String path, final TagResolver... resolvers) {
        String message = config.getString(path);

        if (message == null) {
            log.warn("Missing message: {}", path);
            return Component.text(path);
        }

        try {
            return MiniMessage.miniMessage().deserialize(message, resolvers);
        } catch (Exception e) {
            log.warn("Invalid MiniMessage at {}", path);
            return Component.text(message);
        }
    }

    public Sound getSound(final String path) {
        final String soundName = config.getString(path);

        if (soundName == null || soundName.isBlank()) {
            return null;
        }

        final String normalized = soundName.toLowerCase();

        NamespacedKey key = NamespacedKey.fromString(normalized);

        // ENTITY.PLAYER.LEVELUP
        if (key == null) {
            log.warn("Invalid namespaced key: {}", normalized);
            return null;
        }

        Sound sound = Registry.SOUNDS.get(key);

        if (sound == null) {
            log.warn("Unknown sound: {}", soundName);
        }

        return sound;
    }

    public float getFloat(final String path, float defaultValue) {
        return (float) config.getDouble(path, defaultValue);
    }
}
