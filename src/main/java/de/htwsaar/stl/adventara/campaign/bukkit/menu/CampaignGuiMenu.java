package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignEntryView;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignGuidanceTextLayout;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignMenuView;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignSectionView;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.bukkit.gui.Page;
import de.htwsaar.stl.adventara.bukkit.gui.PaginatedMenu;
import de.htwsaar.stl.adventara.bukkit.gui.Pagination;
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
public class CampaignGuiMenu implements InventoryHolder, PaginatedMenu {

    private static final int ENTRIES_PER_SECTION = 8;
    private static final int GUIDANCE_BUTTON_SLOT = 38;
    private static final int GUIDANCE_PAGE_SIZE = 12;
    private static final int INVENTORY_SIZE = 5 * 9;
    private static final int MAX_GUIDANCE_LINE_WIDTH = 36;
    private static final int PREVIOUS_PAGE_SLOT = 36;
    private static final int PAGE_INFO_SLOT = 40;
    private static final int NEXT_PAGE_SLOT = 44;

    private final Inventory inventory;
    private final CampaignItemFactory itemFactory;
    private final CampaignGuidanceTextLayout guidanceTextLayout = new CampaignGuidanceTextLayout();
    private final Map<Integer, String> selectableCampaigns = new HashMap<>();

    private CampaignMenuView view = new CampaignMenuView(List.of());
    private int currentPage;
    private int maxPage;
    private boolean showingGuidance;
    private int guidancePage;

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

        if (showingGuidance && view.guidance().isPresent()) {
            renderGuidancePage(view.guidance().orElseThrow());
            return;
        }
        showingGuidance = false;
        renderCampaignPages();
    }

    /** Renders the existing campaign sections and their shared pagination toolbar. */
    private void renderCampaignPages() {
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

    /** Renders one bounded page of fully wrapped tracked-campaign guidance text. */
    private void renderGuidancePage(
            CampaignGuidancePresentation guidance
    ) {
        List<String> lines = guidanceTextLayout.wrap(guidance, MAX_GUIDANCE_LINE_WIDTH);
        Page<String> page = new Pagination<String>().page(lines, guidancePage, GUIDANCE_PAGE_SIZE);
        guidancePage = page.currentPage();

        inventory.setItem(0, itemFactory.createGuidanceHeader(guidance));
        inventory.setItem(22, itemFactory.createGuidanceDetailsItem(page.entries()));

        if (page.hasPreviousPage()) {
            inventory.setItem(PREVIOUS_PAGE_SLOT, itemFactory.createPreviousPageItem());
        }
        inventory.setItem(GUIDANCE_BUTTON_SLOT, itemFactory.createBackToCampaignsItem());
        inventory.setItem(PAGE_INFO_SLOT, itemFactory.createGuidancePageItem(
                page.currentPage() + 1, page.maxPage() + 1
        ));
        if (page.hasNextPage()) {
            inventory.setItem(NEXT_PAGE_SLOT, itemFactory.createNextPageItem());
        }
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

    /** Returns whether a click addresses the guidance button currently shown in this view. */
    public boolean isGuidanceButton(int slot) {
        return slot == GUIDANCE_BUTTON_SLOT && view.guidance().isPresent();
    }

    /** Toggles between the campaign list and the prepared guidance detail pages. */
    public void toggleGuidancePage() {
        showingGuidance = !showingGuidance;
        guidancePage = 0;
        render(view);
    }

    public boolean previousPage() {
        if (showingGuidance) {
            if (guidancePage == 0) {
                return false;
            }
            guidancePage--;
            render(view);
            return true;
        }
        if (currentPage == 0) {
            return false;
        }
        currentPage--;
        render(view);
        return true;
    }

    public boolean nextPage() {
        if (showingGuidance) {
            int maxGuidancePage = Math.max(0, (guidanceTextLayout.wrap(
                    view.guidance().orElseThrow(), MAX_GUIDANCE_LINE_WIDTH
            ).size() - 1) / GUIDANCE_PAGE_SIZE);
            if (guidancePage >= maxGuidancePage) {
                return false;
            }
            guidancePage++;
            render(view);
            return true;
        }
        if (currentPage >= maxPage) {
            return false;
        }
        currentPage++;
        render(view);
        return true;
    }

    /** Reports whether a slot is a previous- or next-page control in the active view. */
    @Override
    public boolean isPageButton(int slot) {
        return isPreviousPage(slot) || isNextPage(slot);
    }

    /** Applies a page-control click to the currently visible campaign or guidance pages. */
    @Override
    public void changePage(int slot) {
        if (isPreviousPage(slot)) {
            previousPage();
        } else if (isNextPage(slot)) {
            nextPage();
        }
    }

    /** Renders one status row using the current campaign-list page. */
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

    /** Renders navigation controls and the optional tracked-campaign guidance preview. */
    private void renderToolbar() {
        if (currentPage > 0) {
            inventory.setItem(PREVIOUS_PAGE_SLOT, itemFactory.createPreviousPageItem());
        }
        if (currentPage < maxPage) {
            inventory.setItem(NEXT_PAGE_SLOT, itemFactory.createNextPageItem());
        }
        inventory.setItem(PAGE_INFO_SLOT,
                itemFactory.createPageItem(currentPage + 1, maxPage + 1));
        view.guidance().ifPresent(guidance -> inventory.setItem(
                GUIDANCE_BUTTON_SLOT,
                itemFactory.createNextStepsItem(guidance)
        ));
    }

    /** Calculates list pages from the largest status section. */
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
