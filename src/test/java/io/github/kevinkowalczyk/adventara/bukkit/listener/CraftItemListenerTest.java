package io.github.kevinkowalczyk.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingGameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingGameplayActionRecorder.ItemCraft;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CraftItemListenerTest extends MockBukkitTestBase {

    private final RecordingGameplayActionRecorder recorder = new RecordingGameplayActionRecorder();
    private final CraftItemListener listener = new CraftItemListener(recorder);

    @Nested
    class NormalClick {

        @Test
        void recordsSingleItemAndMultiItemOutputsOnEmptyCursor() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent pickaxe = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.AIR), -1, matrix(Material.IRON_INGOT, 1));
            CraftItemEvent planks = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.RIGHT, InventoryAction.PICKUP_HALF,
                    new ItemStack(Material.AIR), -1, matrix(Material.OAK_LOG, 1));

            // Act
            listener.onCraftItem(pickaxe);
            listener.onCraftItem(planks);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:iron_pickaxe"), 1),
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:oak_planks"), 4));
        }

        @Test
        void recordsOutputWhenCompatibleCursorHasSpace() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.OAK_PLANKS, 60), -1, matrix(Material.OAK_LOG, 1));

            // Act
            listener.onCraftItem(event);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:oak_planks"), 4));
        }

        @Test
        void ignoresClickWhenCursorIsFullOrIncompatible() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent fullPickaxe = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.IRON_PICKAXE, 1), -1, matrix(Material.IRON_INGOT, 1));
            CraftItemEvent overflowingPlanks = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.OAK_PLANKS, 61), -1, matrix(Material.OAK_LOG, 1));
            CraftItemEvent differentItem = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.STICK, 1), -1, matrix(Material.IRON_INGOT, 1));

            // Act
            listener.onCraftItem(fullPickaxe);
            listener.onCraftItem(overflowingPlanks);
            listener.onCraftItem(differentItem);

            // Assert
            assertThat(recorder.itemCrafts()).isEmpty();
        }
    }

    @Nested
    class ShiftClick {

        @Test
        void countsOnlyWholeBatchesFittingIntoLimitedInventorySpace() {
            // Arrange
            Player player = server.addPlayer();
            fillInventoryExcept(player.getInventory(), 2);
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.SHIFT_LEFT,
                    InventoryAction.MOVE_TO_OTHER_INVENTORY, new ItemStack(Material.AIR), -1,
                    pickaxeMatrix(5, 8));

            // Act
            listener.onCraftItem(event);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:iron_pickaxe"), 2));
        }

        @Test
        void boundsShiftClickByTheSmallestIngredientStack() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.SHIFT_LEFT,
                    InventoryAction.MOVE_TO_OTHER_INVENTORY, new ItemStack(Material.AIR), -1,
                    pickaxeMatrix(5, 2));

            // Act
            listener.onCraftItem(event);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:iron_pickaxe"), 2));
        }

        @Test
        void multipliesMultiItemRecipeOutputsAndCountsFinalPartialBatch() {
            // Arrange
            Player player = server.addPlayer();
            fillInventory(player.getInventory(), new ItemStack(Material.COBBLESTONE, 1));
            player.getInventory().setItem(0, new ItemStack(Material.OAK_PLANKS, 54));
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.SHIFT_LEFT,
                    InventoryAction.MOVE_TO_OTHER_INVENTORY, new ItemStack(Material.AIR), -1,
                    matrix(Material.OAK_LOG, 5));

            // Act
            listener.onCraftItem(event);

            // Assert
            // Space is 64 - 54 = 10; 3 batches of 4 planks craft (2 overflow planks are dropped).
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:oak_planks"), 12));
        }

        @Test
        void countsFinalPartialBatchWhenRemainingSpaceIsSmallerThanPerCraft() {
            // Arrange
            Player player = server.addPlayer();
            fillInventory(player.getInventory(), new ItemStack(Material.COBBLESTONE, 1));
            player.getInventory().setItem(0, new ItemStack(Material.OAK_PLANKS, 62));
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.SHIFT_LEFT,
                    InventoryAction.MOVE_TO_OTHER_INVENTORY, new ItemStack(Material.AIR), -1,
                    matrix(Material.OAK_LOG, 1));

            // Act
            listener.onCraftItem(event);

            // Assert
            // Space is 64 - 62 = 2; Minecraft still crafts 4 planks and drops the remaining 2.
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:oak_planks"), 4));
        }

        @Test
        void ignoresShiftClickWhenInventoryIsFull() {
            // Arrange
            Player player = server.addPlayer();
            fillInventory(player.getInventory(), new ItemStack(Material.COBBLESTONE, 1));
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.SHIFT_LEFT,
                    InventoryAction.MOVE_TO_OTHER_INVENTORY, new ItemStack(Material.AIR), -1,
                    pickaxeMatrix(3, 3));

            // Act
            listener.onCraftItem(event);

            // Assert
            assertThat(recorder.itemCrafts()).isEmpty();
        }
    }

    @Nested
    class HotbarAndOffhand {

        @Test
        void recordsHotbarSwapOnlyWhenTargetSlotIsEmpty() {
            // Arrange
            Player player = server.addPlayer();
            player.getInventory().setItem(2, new ItemStack(Material.DIRT, 1));
            CraftItemEvent emptySlot = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.NUMBER_KEY,
                    InventoryAction.HOTBAR_SWAP, new ItemStack(Material.AIR), 1, matrix(Material.OAK_LOG, 1));
            CraftItemEvent occupiedSlot = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.NUMBER_KEY,
                    InventoryAction.HOTBAR_SWAP, new ItemStack(Material.AIR), 2, matrix(Material.OAK_LOG, 1));

            // Act
            listener.onCraftItem(emptySlot);
            listener.onCraftItem(occupiedSlot);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:oak_planks"), 4));
        }

        @Test
        void recordsOffhandSwapOnlyWhenOffhandIsEmpty() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent emptyOffhand = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.SWAP_OFFHAND,
                    InventoryAction.HOTBAR_SWAP, new ItemStack(Material.AIR), -1, pickaxeMatrix(1, 1));
            listener.onCraftItem(emptyOffhand);
            player.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD, 1));
            CraftItemEvent occupiedOffhand = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.SWAP_OFFHAND,
                    InventoryAction.HOTBAR_SWAP, new ItemStack(Material.AIR), -1, pickaxeMatrix(1, 1));

            // Act
            listener.onCraftItem(occupiedOffhand);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:iron_pickaxe"), 1));
        }
    }

    @Nested
    class Drop {

        @Test
        void recordsOneRecipeOutputWhenDroppedWithEmptyCursor() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.DROP,
                    InventoryAction.DROP_ONE_SLOT, new ItemStack(Material.AIR), -1, matrix(Material.OAK_LOG, 3));

            // Act
            listener.onCraftItem(event);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:oak_planks"), 4));
        }

        @Test
        void recordsAllIngredientBatchesWhenControlDroppedWithEmptyCursor() {
            // Arrange
            Player player = server.addPlayer();
            fillInventory(player.getInventory(), new ItemStack(Material.COBBLESTONE, 1));
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), ClickType.CONTROL_DROP,
                    InventoryAction.DROP_ALL_SLOT, new ItemStack(Material.AIR), -1, matrix(Material.OAK_LOG, 3));

            // Act
            listener.onCraftItem(event);

            // Assert
            assertThat(recorder.itemCrafts()).containsExactly(
                    new ItemCraft(player.getUniqueId(), new ItemKey("minecraft:oak_planks"), 12));
        }

        @ParameterizedTest
        @EnumSource(value = ClickType.class, names = {"DROP", "CONTROL_DROP"})
        void ignoresDropWhenCursorIsNotEmpty(ClickType click) {
            // Arrange
            Player player = server.addPlayer();
            InventoryAction action = click == ClickType.DROP
                    ? InventoryAction.DROP_ONE_SLOT : InventoryAction.DROP_ALL_SLOT;
            CraftItemEvent event = craftEvent(
                    player, new ItemStack(Material.OAK_PLANKS, 4), click, action,
                    new ItemStack(Material.STICK, 1), -1, matrix(Material.OAK_LOG, 3));

            // Act
            listener.onCraftItem(event);

            // Assert
            assertThat(recorder.itemCrafts()).isEmpty();
        }
    }

    @Nested
    class IgnoredEvents {

        @Test
        void ignoresCancelledEventAndDeniedResult() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent cancelled = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.AIR), -1, pickaxeMatrix(1, 1));
            when(cancelled.isCancelled()).thenReturn(true);
            CraftItemEvent denied = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.AIR), -1, pickaxeMatrix(1, 1));
            when(denied.getResult()).thenReturn(Event.Result.DENY);

            // Act
            listener.onCraftItem(cancelled);
            listener.onCraftItem(denied);

            // Assert
            assertThat(recorder.itemCrafts()).isEmpty();
        }

        @Test
        void ignoresEmptyResultAndNonTakeClicks() {
            // Arrange
            Player player = server.addPlayer();
            CraftItemEvent emptyResult = craftEvent(
                    player, new ItemStack(Material.AIR), ClickType.LEFT, InventoryAction.PICKUP_ALL,
                    new ItemStack(Material.AIR), -1, matrix(Material.OAK_LOG, 1));
            CraftItemEvent nothing = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.LEFT, InventoryAction.NOTHING,
                    new ItemStack(Material.AIR), -1, pickaxeMatrix(1, 1));
            CraftItemEvent doubleClick = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.DOUBLE_CLICK,
                    InventoryAction.COLLECT_TO_CURSOR, new ItemStack(Material.AIR), -1, pickaxeMatrix(1, 1));
            CraftItemEvent middleClick = craftEvent(
                    player, new ItemStack(Material.IRON_PICKAXE, 1), ClickType.MIDDLE,
                    InventoryAction.CLONE_STACK, new ItemStack(Material.AIR), -1, pickaxeMatrix(1, 1));

            // Act
            listener.onCraftItem(emptyResult);
            listener.onCraftItem(nothing);
            listener.onCraftItem(doubleClick);
            listener.onCraftItem(middleClick);

            // Assert
            assertThat(recorder.itemCrafts()).isEmpty();
        }

        @Test
        void listensOnlyToCraftItemEventSoPreviewsCraftersAndInventoryChangesAreIgnored() {
            // Act
            List<String> eventTypes = Arrays.stream(CraftItemListener.class.getDeclaredMethods())
                    .filter(method -> method.isAnnotationPresent(EventHandler.class))
                    .map(method -> method.getParameterTypes()[0].getName())
                    .toList();

            // Assert
            assertThat(eventTypes).containsExactly(CraftItemEvent.class.getName());
        }
    }

    private static CraftItemEvent craftEvent(
            Player player,
            ItemStack result,
            ClickType click,
            InventoryAction action,
            ItemStack cursor,
            int hotbarButton,
            ItemStack[] matrix
    ) {
        CraftItemEvent event = mock(CraftItemEvent.class);
        CraftingInventory crafting = mock(CraftingInventory.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getCurrentItem()).thenReturn(result);
        when(event.getClick()).thenReturn(click);
        when(event.getAction()).thenReturn(action);
        when(event.getCursor()).thenReturn(cursor);
        when(event.getHotbarButton()).thenReturn(hotbarButton);
        when(event.isShiftClick()).thenReturn(click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT);
        when(event.getInventory()).thenReturn(crafting);
        when(crafting.getMatrix()).thenReturn(matrix);
        when(event.getResult()).thenReturn(Event.Result.ALLOW);
        return event;
    }

    private static ItemStack[] matrix(Material material, int amount) {
        return new ItemStack[]{new ItemStack(material, amount), null, null, null};
    }

    private static ItemStack[] pickaxeMatrix(int ingots, int sticks) {
        return new ItemStack[]{
                new ItemStack(Material.IRON_INGOT, ingots),
                new ItemStack(Material.IRON_INGOT, ingots),
                new ItemStack(Material.IRON_INGOT, ingots),
                null, new ItemStack(Material.STICK, sticks), null,
                null, new ItemStack(Material.STICK, sticks), null
        };
    }

    private static void fillInventoryExcept(PlayerInventory inventory, int emptySlots) {
        ItemStack[] contents = new ItemStack[inventory.getStorageContents().length];
        for (int i = 0; i < contents.length - emptySlots; i++) {
            contents[i] = new ItemStack(Material.COBBLESTONE, 1);
        }
        inventory.setStorageContents(contents);
    }

    private static void fillInventory(PlayerInventory inventory, ItemStack filler) {
        fillInventoryExcept(inventory, 0);
        ItemStack[] contents = inventory.getStorageContents();
        Arrays.fill(contents, filler.clone());
        inventory.setStorageContents(contents);
    }
}
