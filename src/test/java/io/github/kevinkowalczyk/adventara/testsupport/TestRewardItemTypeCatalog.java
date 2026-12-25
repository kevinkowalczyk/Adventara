package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Platform fixture for reward definitions without a running server.
 *
 * @param enchantableItems the items each enchantment can be applied to
 */
public record TestRewardItemTypeCatalog(
        Set<String> items, Map<String, Set<String>> enchantableItems
) implements RewardItemTypeCatalog {

    public TestRewardItemTypeCatalog {
        items = Set.copyOf(items);
        enchantableItems = Map.copyOf(enchantableItems);
    }

    /**
     * Knows every vanilla item and enchantment by the constant names of the Paper API, read
     * without initializing the registry-backed classes, and applies the vanilla rules for which
     * enchantments fit which items.
     */
    public static TestRewardItemTypeCatalog vanilla() {
        Set<String> items = constantKeys("org.bukkit.inventory.ItemType");
        Map<String, Set<String>> enchantable = new HashMap<>();
        for (String enchantment : constantKeys("org.bukkit.enchantments.Enchantment")) {
            Predicate<String> fits = fits(enchantment.substring("minecraft:".length()));
            enchantable.put(enchantment, items.stream()
                    .filter(item -> fits.test(item.substring("minecraft:".length())))
                    .collect(Collectors.toUnmodifiableSet()));
        }
        return new TestRewardItemTypeCatalog(items, enchantable);
    }

    @Override
    public boolean supportsItem(ItemKey item) {
        return items.contains(item.namespacedKey());
    }

    @Override
    public boolean supportsEnchantment(String enchantment) {
        return enchantableItems.containsKey(enchantment);
    }

    @Override
    public boolean canEnchant(ItemKey item, String enchantment) {
        return enchantableItems.getOrDefault(enchantment, Set.of()).contains(item.namespacedKey());
    }

    private static Set<String> constantKeys(String className) {
        try {
            Class<?> type = Class.forName(className, false, TestRewardItemTypeCatalog.class.getClassLoader());
            return Arrays.stream(type.getFields())
                    .filter(field -> Modifier.isStatic(field.getModifiers()))
                    .filter(field -> field.getType().isAssignableFrom(type) || type.isAssignableFrom(field.getType()))
                    .map(Field::getName)
                    .filter(name -> !name.equals("AIR"))
                    .map(name -> "minecraft:" + name.toLowerCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** Supported items per enchantment as in vanilla, by item path. */
    private static Predicate<String> fits(String enchantment) {
        return switch (enchantment) {
            case "sharpness", "smite", "bane_of_arthropods" -> sword().or(axe()).or(smiteMace(enchantment));
            case "knockback", "looting", "sweeping_edge" -> sword();
            case "fire_aspect" -> sword().or(is("mace"));
            case "efficiency" -> miningTool().or(is("shears"));
            case "silk_touch", "fortune" -> miningTool();
            case "protection", "fire_protection", "blast_protection", "projectile_protection", "thorns",
                 "binding_curse" -> armor();
            case "feather_falling", "depth_strider", "frost_walker", "soul_speed" -> endsWith("_boots");
            case "swift_sneak" -> endsWith("_leggings");
            case "respiration", "aqua_affinity" -> endsWith("_helmet");
            case "power", "punch", "flame", "infinity" -> is("bow");
            case "multishot", "quick_charge", "piercing" -> is("crossbow");
            case "loyalty", "riptide", "channeling", "impaling" -> is("trident");
            case "luck_of_the_sea", "lure" -> is("fishing_rod");
            case "density", "breach", "wind_burst" -> is("mace");
            case "unbreaking", "mending", "vanishing_curse" -> durable();
            default -> item -> false;
        };
    }

    private static Predicate<String> smiteMace(String enchantment) {
        return enchantment.equals("sharpness") ? item -> false : is("mace");
    }

    private static Predicate<String> sword() {
        return endsWith("_sword");
    }

    private static Predicate<String> axe() {
        return item -> item.endsWith("_axe") && !item.endsWith("_pickaxe");
    }

    private static Predicate<String> miningTool() {
        return endsWith("_pickaxe").or(endsWith("_shovel")).or(endsWith("_hoe")).or(axe());
    }

    private static Predicate<String> armor() {
        return endsWith("_helmet").or(endsWith("_chestplate")).or(endsWith("_leggings")).or(endsWith("_boots"));
    }

    private static Predicate<String> durable() {
        return sword().or(miningTool()).or(armor()).or(is("bow")).or(is("crossbow")).or(is("trident"))
                .or(is("fishing_rod")).or(is("shears")).or(is("shield")).or(is("elytra")).or(is("mace"))
                .or(is("flint_and_steel")).or(is("carrot_on_a_stick")).or(is("brush"));
    }

    private static Predicate<String> is(String item) {
        return item::equals;
    }

    private static Predicate<String> endsWith(String suffix) {
        return item -> item.endsWith(suffix);
    }
}
