package de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.mapper;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItem;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItemEnchantment;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.definition.config.RewardItemConfig;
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
