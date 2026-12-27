package io.github.kevinkowalczyk.adventara.quest.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.inventory.ComplexRecipeMock;

class BukkitCraftableItemCatalogMockBukkitTest extends MockBukkitTestBase {

    private final BukkitCraftableItemCatalog catalog = new BukkitCraftableItemCatalog();

    @Nested
    class IsCraftable {

        @Test
        void recognizesShapedAndShapelessRecipesAsCraftable() {
            // Arrange
            var shapedKey = new NamespacedKey(plugin, "test_iron_pickaxe");
            var shaped = new ShapedRecipe(shapedKey, new ItemStack(Material.IRON_PICKAXE))
                    .shape("III", " S ", " S ")
                    .setIngredient('I', Material.IRON_INGOT)
                    .setIngredient('S', Material.STICK);
            var shapelessKey = new NamespacedKey(plugin, "test_oak_planks");
            var shapeless = new ShapelessRecipe(shapelessKey, new ItemStack(Material.OAK_PLANKS, 4))
                    .addIngredient(Material.OAK_LOG);
            server.addRecipe(shaped);
            server.addRecipe(shapeless);

            // Act
            boolean pickaxe = catalog.isCraftable(new ItemKey("minecraft:iron_pickaxe"));
            boolean planks = catalog.isCraftable(new ItemKey("minecraft:oak_planks"));

            // Assert
            assertThat(pickaxe).isTrue();
            assertThat(planks).isTrue();
        }

        @Test
        void ignoresNonCraftingRecipesAndUncraftableItems() {
            // Arrange
            var furnaceKey = new NamespacedKey(plugin, "test_charcoal");
            var furnace = new FurnaceRecipe(
                    furnaceKey, new ItemStack(Material.CHARCOAL), Material.OAK_LOG, 0.15f, 200);
            server.addRecipe(furnace);

            // Act
            boolean charcoal = catalog.isCraftable(new ItemKey("minecraft:charcoal"));
            boolean bedrock = catalog.isCraftable(new ItemKey("minecraft:bedrock"));
            boolean air = catalog.isCraftable(new ItemKey("minecraft:air"));

            // Assert
            assertThat(charcoal).isFalse();
            assertThat(bedrock).isFalse();
            assertThat(air).isFalse();
        }

        @Test
        void recognizesComplexRecipesWithEmptyResultByRecipeKey() {
            // Arrange
            server.clearRecipes();
            server.addRecipe(new ComplexRecipeMock(NamespacedKey.minecraft("firework_rocket"), ItemStack.empty()));
            server.addRecipe(new FurnaceRecipe(
                    new NamespacedKey(plugin, "test_charcoal"),
                    new ItemStack(Material.CHARCOAL), Material.OAK_LOG, 0.15f, 200));

            // Act
            boolean fireworkRocket = catalog.isCraftable(new ItemKey("minecraft:firework_rocket"));
            boolean charcoal = catalog.isCraftable(new ItemKey("minecraft:charcoal"));
            boolean bedrock = catalog.isCraftable(new ItemKey("minecraft:bedrock"));

            // Assert
            assertThat(fireworkRocket).isTrue();
            assertThat(charcoal).isFalse();
            assertThat(bedrock).isFalse();
        }
    }
}
