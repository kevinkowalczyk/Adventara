package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItemEnchantment;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardItemConfig;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Maps a validated raw reward item to its domain definition. */
@Component
public class RewardItemMapper {

    public RewardItem map(String id, RewardItemConfig config) {
        List<RewardItemEnchantment> enchantments = config.getEnchantments() == null ? List.of()
                : config.getEnchantments().stream()
                        .map(enchantment -> new RewardItemEnchantment(
                                namespacedKey(enchantment.getName()), enchantment.getLevel()))
                        .toList();
        return new RewardItem(RewardItem.normalizeId(id), new ItemKey(namespacedKey(config.getItem())),
                Optional.ofNullable(config.getName()).map(String::strip), enchantments);
    }

    /** Accepts {@code bread} as well as {@code minecraft:bread}. */
    public static String namespacedKey(String value) {
        String normalized = value.strip().toLowerCase(Locale.ROOT);
        return normalized.contains(":") ? normalized : "minecraft:" + normalized;
    }
}
