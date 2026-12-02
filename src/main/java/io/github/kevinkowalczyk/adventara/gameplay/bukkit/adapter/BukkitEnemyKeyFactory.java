package io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.entity.EntityType;
import org.springframework.stereotype.Component;

/** Captures the source identity during the original entity event, without retaining the entity. */
@Component
public class BukkitEnemyKeyFactory {

    /**
     * Captures an entity type's neutral identity in the original entity execution context.
     *
     * @param type the type of the entity whose death is being processed
     * @return the immutable entity source key, or empty for the platform's unknown sentinel
     */
    public Optional<EnemyKey> capture(EntityType type) {
        Objects.requireNonNull(type, "type");
        if (type == EntityType.UNKNOWN) {
            return Optional.empty();
        }
        return Optional.of(new EnemyKey(type.getKey().toString()));
    }
}
