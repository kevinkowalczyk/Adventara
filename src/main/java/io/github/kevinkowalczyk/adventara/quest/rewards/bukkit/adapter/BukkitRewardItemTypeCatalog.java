package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemType;
import org.springframework.stereotype.Component;

/** Validates reward items and enchantments against the running server's registries. */
@Component
public class BukkitRewardItemTypeCatalog implements RewardItemTypeCatalog {

    @Override
    public boolean supportsItem(ItemKey item) {
        Objects.requireNonNull(item, "item");
        return itemType(item).isPresent();
    }

    @Override
    public boolean supportsEnchantment(String enchantment) {
        Objects.requireNonNull(enchantment, "enchantment");
        return enchantment(enchantment).isPresent();
    }

    @Override
    public boolean canEnchant(ItemKey item, String enchantment) {
        Optional<ItemType> type = itemType(item);
        Optional<Enchantment> bukkitEnchantment = enchantment(enchantment);
        return type.isPresent() && bukkitEnchantment.isPresent()
                && bukkitEnchantment.get().canEnchantItem(type.get().createItemStack());
    }

    static Optional<ItemType> itemType(ItemKey item) {
        return Optional.ofNullable(NamespacedKey.fromString(item.namespacedKey()))
                .map(RegistryAccess.registryAccess().getRegistry(RegistryKey.ITEM)::get)
                .filter(type -> type != ItemType.AIR);
    }

    static Optional<Enchantment> enchantment(String key) {
        return Optional.ofNullable(NamespacedKey.fromString(key)).map(RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)::get);
    }
}
