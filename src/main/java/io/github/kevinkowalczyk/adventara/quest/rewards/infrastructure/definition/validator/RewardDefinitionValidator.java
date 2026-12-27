package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionValidator;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardItemConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardItemEnchantmentConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * Checks every reward item and reports all problems at once: ids must be unique ignoring case and
 * must not shadow a built-in reward, items and enchantments must exist on the server, and each
 * enchantment must fit its item and appear only once.
 */
@Component
@RequiredArgsConstructor
public class RewardDefinitionValidator implements DefinitionValidator<RewardFileConfig> {

    static final int MAX_ENCHANTMENT_LEVEL = 255;

    private final RewardItemTypeCatalog catalog;

    @Override
    public void validate(RewardFileConfig config, ConfigProblems problems) {
        if (config.getRewards() == null) {
            return;
        }
        Map<String, String> normalizedIds = new HashMap<>();
        config.getRewards().forEach((id, item) -> {
            String path = "rewards." + id;
            validateId(id, path, normalizedIds, problems);
            if (item == null) {
                problems.add(path, "must not be empty");
            } else {
                validateItem(item, path, problems);
            }
        });
    }

    private static void validateId(String id, String path, Map<String, String> normalizedIds,
            ConfigProblems problems) {
        if (StringUtils.isBlank(id)) {
            problems.add(path, "needs an id that is not blank");
            return;
        }
        String previous = normalizedIds.putIfAbsent(RewardItem.normalizeId(id), id);
        problems.check(previous == null, path, "has the same id as " + previous + " (ids ignore case)");
        RewardType.builtIn(id).ifPresent(builtIn ->
                problems.add(path, "uses an id that is reserved for the built-in reward " + builtIn));
    }

    private void validateItem(RewardItemConfig item, String path, ConfigProblems problems) {
        ItemKey supportedItem = validateItemKey(item.getItem(), path + ".item", problems);
        if (item.getName() != null) {
            problems.notBlank(path + ".name", item.getName());
        }
        Set<String> seen = new HashSet<>();
        problems.each(path + ".enchantments", item.getEnchantments(), (where, enchantment) ->
                validateEnchantment(enchantment, where, supportedItem, seen, problems));
    }

    /** @return the item, or null if the server does not know it */
    private ItemKey validateItemKey(String item, String path, ConfigProblems problems) {
        if (!problems.notBlank(path, item)) {
            return null;
        }
        ItemKey key = new ItemKey(RewardItemMapper.namespacedKey(item));
        if (!catalog.supportsItem(key)) {
            problems.add(path, "is no known item: " + item);
            return null;
        }
        return key;
    }

    /** @param item the supported item, or null when the item itself is invalid */
    private void validateEnchantment(RewardItemEnchantmentConfig enchantment, String path, ItemKey item,
            Set<String> seen, ConfigProblems problems) {
        problems.required(path + ".level", enchantment.getLevel(), "must be between 1 and " + MAX_ENCHANTMENT_LEVEL,
                level -> level >= 1 && level <= MAX_ENCHANTMENT_LEVEL);
        String name = path + ".name";
        if (!problems.notBlank(name, enchantment.getName())) {
            return;
        }
        String key = RewardItemMapper.namespacedKey(enchantment.getName());
        problems.check(seen.add(key), name, "is used more than once: " + key);
        if (!catalog.supportsEnchantment(key)) {
            problems.add(name, "is no known enchantment: " + enchantment.getName());
        } else if (item != null && !catalog.canEnchant(item, key)) {
            problems.add(name, "cannot be applied to " + item.namespacedKey() + ": " + key);
        }
    }
}
