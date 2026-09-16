package de.htwsaar.stl.questplugin.campaign.bukkit.menu;

import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignEntryView;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignMenuView;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignSectionView;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Paper inventory used to render the immutable campaign view. Available
 * campaigns can be started and in-progress campaigns can be selected.
 */
public class CampaignGuiMenu implements InventoryHolder {

    private static final int INVENTORY_SIZE = 5 * 9;
    private static final int ENTRIES_PER_SECTION = 8;
    private static final int PREVIOUS_PAGE_SLOT = 36;
    private static final int PAGE_INFO_SLOT = 40;
    private static final int NEXT_PAGE_SLOT = 44;

    private final Inventory inventory;
    private final CampaignItemFactory itemFactory;
    private final Map<Integer, String> selectableCampaigns = new HashMap<>();

    private CampaignMenuView view = new CampaignMenuView(List.of());
    private int currentPage;
    private int maxPage;

    public CampaignGuiMenu(CampaignItemFactory itemFactory) {
        this.itemFactory = itemFactory;
        this.inventory = Bukkit.createInventory(
                this,
                INVENTORY_SIZE,
                Component.text("Campaigns", NamedTextColor.GOLD)
                        .decoration(TextDecoration.ITALIC, false)
        );
    }

    /** Replaces all visible items with the supplied read-only snapshot. */
    public void render(CampaignMenuView view) {
        this.view = view;
        this.maxPage = calculateMaxPage(view);
        this.currentPage = Math.min(currentPage, maxPage);

        inventory.clear();
        selectableCampaigns.clear();

        Map<CampaignStatus, CampaignSectionView> sections = new EnumMap<>(CampaignStatus.class);
        view.sections().forEach(section -> sections.put(section.status(), section));

        List<CampaignStatus> order = List.of(
                CampaignStatus.IN_PROGRESS,
                CampaignStatus.AVAILABLE,
                CampaignStatus.LOCKED,
                CampaignStatus.COMPLETED
        );

        for (int row = 0; row < order.size(); row++) {
            CampaignStatus status = order.get(row);
            CampaignSectionView section = sections.getOrDefault(
                    status,
                    new CampaignSectionView(status, List.of())
            );
            renderSection(row, section);
        }

        renderToolbar();
    }

    public Optional<String> getSelectableCampaignId(int slot) {
        return Optional.ofNullable(selectableCampaigns.get(slot));
    }

    public boolean isPreviousPage(int slot) {
        return slot == PREVIOUS_PAGE_SLOT;
    }

    public boolean isNextPage(int slot) {
        return slot == NEXT_PAGE_SLOT;
    }

    public boolean previousPage() {
        if (currentPage == 0) {
            return false;
        }
        currentPage--;
        render(view);
        return true;
    }

    public boolean nextPage() {
        if (currentPage >= maxPage) {
            return false;
        }
        currentPage++;
        render(view);
        return true;
    }

    private void renderSection(int row, CampaignSectionView section) {
        inventory.setItem(row * 9,
                itemFactory.createSectionHeader(section.status(), section.entries().size()));

        int start = currentPage * ENTRIES_PER_SECTION;
        int end = Math.min(start + ENTRIES_PER_SECTION, section.entries().size());

        for (int index = start; index < end; index++) {
            CampaignEntryView campaign = section.entries().get(index);
            int slot = row * 9 + (index - start) + 1;
            inventory.setItem(slot, itemFactory.createCampaignItem(campaign));

            if (campaign.status() == CampaignStatus.AVAILABLE
                    || campaign.status() == CampaignStatus.IN_PROGRESS) {
                selectableCampaigns.put(slot, campaign.campaignId());
            }
        }
    }

    private void renderToolbar() {
        if (currentPage > 0) {
            inventory.setItem(PREVIOUS_PAGE_SLOT, itemFactory.createPreviousPageItem());
        }
        if (currentPage < maxPage) {
            inventory.setItem(NEXT_PAGE_SLOT, itemFactory.createNextPageItem());
        }
        inventory.setItem(PAGE_INFO_SLOT,
                itemFactory.createPageItem(currentPage + 1, maxPage + 1));
    }

    private int calculateMaxPage(CampaignMenuView view) {
        int largestSection = view.sections().stream()
                .mapToInt(section -> section.entries().size())
                .max()
                .orElse(0);
        return Math.max(0, (largestSection - 1) / ENTRIES_PER_SECTION);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
