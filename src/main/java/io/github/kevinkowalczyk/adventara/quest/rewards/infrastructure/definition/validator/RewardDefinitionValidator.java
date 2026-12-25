package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardItemConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardItemEnchantmentConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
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
public class RewardDefinitionValidator {

    static final int MAX_ENCHANTMENT_LEVEL = 255;

    private final RewardItemTypeCatalog catalog;

    public List<RewardValidationResult> validate(RewardFileConfig config) {
        List<RewardValidationResult> errors = new ArrayList<>();
        if (config.getRewards() == null) {
            return errors;
        }
        Map<String, String> normalizedIds = new HashMap<>();
        config.getRewards().forEach((id, item) -> {
            String path = "rewards." + id;
            validateId(id, path, normalizedIds, errors);
            if (item == null) {
                errors.add(new RewardValidationResult(path, "definition must not be empty"));
                return;
            }
            validateItem(item, path, errors);
        });
        return errors;
    }

    private static void validateId(String id, String path, Map<String, String> normalizedIds,
            List<RewardValidationResult> errors) {
        if (StringUtils.isBlank(id)) {
            errors.add(new RewardValidationResult(path, "id must not be blank"));
            return;
        }
        String previous = normalizedIds.putIfAbsent(RewardItem.normalizeId(id), id);
        if (previous != null) {
            errors.add(new RewardValidationResult(path, "id duplicates " + previous + " (ids ignore case)"));
        }
        if (RewardType.builtIn(id).isPresent()) {
            errors.add(new RewardValidationResult(path, "id is reserved for the built-in reward "
                    + RewardType.builtIn(id).get()));
        }
    }

    private void validateItem(RewardItemConfig item, String path, List<RewardValidationResult> errors) {
        boolean itemSupported = false;
        ItemKey itemKey = null;
        if (StringUtils.isBlank(item.getItem())) {
            errors.add(new RewardValidationResult(path + ".item", "must not be blank"));
        } else {
            itemKey = new ItemKey(RewardItemMapper.namespacedKey(item.getItem()));
            itemSupported = catalog.supportsItem(itemKey);
            if (!itemSupported) {
                errors.add(new RewardValidationResult(path + ".item", "unknown item " + item.getItem()));
            }
        }
        if (item.getName() != null && item.getName().isBlank()) {
            errors.add(new RewardValidationResult(path + ".name", "must not be blank when set"));
        }
        List<RewardItemEnchantmentConfig> enchantments =
                item.getEnchantments() == null ? List.of() : item.getEnchantments();
        Set<String> seen = new HashSet<>();
        for (int index = 0; index < enchantments.size(); index++) {
            validateEnchantment(enchantments.get(index), path + ".enchantments[" + (index + 1) + "]",
                    itemSupported ? itemKey : null, seen, errors);
        }
    }

    /** @param item the supported item, or null when the item itself is invalid */
    private void validateEnchantment(RewardItemEnchantmentConfig enchantment, String path, ItemKey item,
            Set<String> seen, List<RewardValidationResult> errors) {
        if (enchantment == null) {
            errors.add(new RewardValidationResult(path, "definition must not be empty"));
            return;
        }
        if (enchantment.getLevel() == null || enchantment.getLevel() < 1
                || enchantment.getLevel() > MAX_ENCHANTMENT_LEVEL) {
            errors.add(new RewardValidationResult(path + ".level",
                    "must be between 1 and " + MAX_ENCHANTMENT_LEVEL));
        }
        if (StringUtils.isBlank(enchantment.getName())) {
            errors.add(new RewardValidationResult(path + ".name", "must not be blank"));
            return;
        }
        String key = RewardItemMapper.namespacedKey(enchantment.getName());
        if (!seen.add(key)) {
            errors.add(new RewardValidationResult(path + ".name", "duplicate enchantment " + key));
        }
        if (!catalog.supportsEnchantment(key)) {
            errors.add(new RewardValidationResult(path + ".name", "unknown enchantment " + enchantment.getName()));
        } else if (item != null && !catalog.canEnchant(item, key)) {
            errors.add(new RewardValidationResult(path + ".name",
                    key + " cannot be applied to " + item.namespacedKey()));
        }
    }
}
