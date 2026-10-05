package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.achievement.bukkit.menu.AchievementPage;
import de.htwsaar.stl.adventara.achievement.bukkit.menu.AchievementPageState;
import de.htwsaar.stl.adventara.achievement.bukkit.menu.AchievementPages;
import de.htwsaar.stl.adventara.achievement.bukkit.menu.AchievementStatusFilter;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementOverview;
import de.htwsaar.stl.adventara.bukkit.gui.PaginatedMenu;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/** One player's presentation and navigation state, accessed in that player's context. */
public final class AchievementGui implements InventoryHolder, PaginatedMenu {
    private static final int INVENTORY_SIZE = 54;
    private static final int MESSAGE_SLOT = 22;
    private static final int PREVIOUS_PAGE_SLOT = 45;
    private static final int STATUS_FILTER_SLOT = 46;
    private static final int PAGE_INFO_SLOT = 49;
    private static final int CATEGORY_FILTER_SLOT = 50;
    private static final int NEXT_PAGE_SLOT = 53;

    private final UUID player;
    private final AchievementFactory itemFactory;
    private final Inventory inventory;
    private final AchievementPageState navigation = new AchievementPageState();
    private List<String> categories = List.of();
    private int pageCount = 1;

    public AchievementGui(UUID player, AchievementFactory itemFactory) {
        this.player = player;
        this.itemFactory = itemFactory;
        inventory = Bukkit.createInventory(this, INVENTORY_SIZE, Component.text("Achievements"));
    }

    public UUID player() {
        return player;
    }

    /** Renders immutable cache data; does not load data or unlock achievements. */
    public void render(AchievementOverview overview) {
        inventory.clear();
        categories = overview.entries().stream()
                .map(entry -> entry.achievement().category())
                .distinct()
                .sorted()
                .toList();
        if (overview.ready() && navigation.category() != null
                && !categories.contains(navigation.category())) {
            navigation.selectCategory(null);
        }
        AchievementPage page = AchievementPages.create(overview, navigation);
        pageCount = page.pageCount();
        if (!page.ready()) {
            renderMessage(page.failed() ? Material.BARRIER : Material.CLOCK,
                    page.failed() ? "Achievements could not be loaded" : "Loading achievements…");
            return;
        }
        for (int slot = 0; slot < page.entries().size(); slot++) {
            inventory.setItem(slot, itemFactory.createAchievementItem(page.entries().get(slot)));
        }
        if (page.entries().isEmpty()) {
            renderMessage(Material.PAPER, "No matching achievements");
        }
        renderToolbar(page, overview);
    }

    public void renderUnavailable() {
        inventory.clear();
        renderMessage(Material.BARRIER, "Achievements are unavailable");
    }

    private void renderMessage(Material material, String message) {
        inventory.setItem(MESSAGE_SLOT, itemFactory.label(material, message));
    }

    private void renderToolbar(AchievementPage page, AchievementOverview overview) {
        for (int slot = AchievementPages.CONTENT_SIZE; slot < INVENTORY_SIZE; slot++) {
            inventory.setItem(slot, itemFactory.label(Material.BLACK_STAINED_GLASS_PANE, " "));
        }
        boolean hasPrevious = page.pageIndex() > 0;
        boolean hasNext = page.pageIndex() + 1 < page.pageCount();
        inventory.setItem(PREVIOUS_PAGE_SLOT,
                itemFactory.label(hasPrevious ? Material.ARROW : Material.GRAY_DYE,
                        hasPrevious ? "← Previous page" : "← First page",
                        hasPrevious ? "Left click to go back" : "You are on the first page"));
        inventory.setItem(NEXT_PAGE_SLOT,
                itemFactory.label(hasNext ? Material.ARROW : Material.GRAY_DYE,
                        hasNext ? "Next page →" : "Last page →",
                        hasNext ? "Left click to continue" : "You are on the last page"));
        inventory.setItem(STATUS_FILTER_SLOT,
                itemFactory.createFilterItem(Material.HOPPER, "Status",
                        Arrays.stream(AchievementStatusFilter.values())
                                .map(AchievementStatusFilter::displayName).toList(),
                        navigation.status().ordinal()));
        inventory.setItem(PAGE_INFO_SLOT,
                itemFactory.label(Material.BOOK,
                        "Achievements • Page " + (page.pageIndex() + 1) + " / " + page.pageCount(),
                        "",
                        "Unlocked: " + overview.entries().stream()
                                .filter(entry -> entry.completed()).count()
                                + " / " + overview.entries().size(),
                        "Matching filter: " + page.total(),
                        "Showing: " + page.entries().size()));
        List<String> categoryOptions = new ArrayList<>();
        categoryOptions.add("ALL");
        categoryOptions.addAll(categories);
        inventory.setItem(CATEGORY_FILTER_SLOT,
                itemFactory.createFilterItem(Material.COMPASS, "Category",
                        categoryOptions, navigation.category() == null
                                ? 0 : categories.indexOf(navigation.category()) + 1));
    }

    @Override
    public boolean isPageButton(int slot) {
        return slot == PREVIOUS_PAGE_SLOT || slot == NEXT_PAGE_SLOT;
    }

    @Override
    public void changePage(int slot) {
        switch (slot) {
            case PREVIOUS_PAGE_SLOT -> navigation.previous();
            case NEXT_PAGE_SLOT -> navigation.next(pageCount);
            default -> {
                return;
            }
        }
    }

    public boolean isFilterButton(int slot) {
        return slot == STATUS_FILTER_SLOT || slot == CATEGORY_FILTER_SLOT;
    }

    public void changeFilter(int slot, boolean backwards) {
        switch (slot) {
            case STATUS_FILTER_SLOT -> navigation.selectStatus(backwards
                    ? navigation.status().previous() : navigation.status().next());
            case CATEGORY_FILTER_SLOT -> navigation.cycleCategory(categories, backwards);
            default -> {
                return;
            }
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
