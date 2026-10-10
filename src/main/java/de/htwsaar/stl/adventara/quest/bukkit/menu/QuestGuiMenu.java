package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.bukkit.gui.Page;
import de.htwsaar.stl.adventara.bukkit.gui.PaginatedMenu;
import de.htwsaar.stl.adventara.bukkit.gui.Pagination;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignGuidanceTextLayout;
import de.htwsaar.stl.adventara.quest.bukkit.menu.filter.QuestScopeFilter;
import de.htwsaar.stl.adventara.quest.bukkit.menu.filter.QuestStatusFilter;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestJournalView;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestView;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public class QuestGuiMenu implements InventoryHolder, PaginatedMenu {

    private final Pagination<QuestView> pagination = new Pagination<>();

    private final Inventory inventory;
    private final QuestItemFactory itemFactory;
    private final Map<Integer, String> slotToQuest = new HashMap<>();

    private static final int MAX_QUESTS_PER_PAGE = 45;

    private static final int FILTER_QUEST_SCOPE_SLOT = 48;
    private static final int FILTER_QUEST_STATUS_SLOT = 50;
    private static final int NEXT_PAGE = 53;
    private static final int PREVIOUS_PAGE = 45;
    private final static int GUIDANCE_DETAILS_SLOT = 49;
    private static final int GUIDANCE_LINES_PER_PAGE = 12;
    private static final int GUIDANCE_LINE_WIDTH = 38;

    private int currentPage = 0;
    private int guidancePage = 0;
    private boolean showingGuidanceDetails;
    private QuestJournalView currentView = new QuestJournalView(
            List.of(), Optional.empty(), Optional.empty());
    private Optional<String> guidanceCampaignId = Optional.empty();
    private final Pagination<String> guidancePagination = new Pagination<>();
    private final CampaignGuidanceTextLayout guidanceTextLayout = new CampaignGuidanceTextLayout();

    private QuestStatusFilter statusFilter = QuestStatusFilter.ALL;
    private QuestScopeFilter scopeFilter = QuestScopeFilter.CURRENT;

    public QuestGuiMenu(QuestItemFactory questItemFactory) {
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Quest Menu"));
        this.itemFactory = questItemFactory;
    }

    /** Renders prepared quest cards or the separate tracked-campaign guidance detail page. */
    public void render(QuestJournalView view) {
        if (!guidanceCampaignId.equals(view.guidanceCampaignId())) {
            guidancePage = 0;
            guidanceCampaignId = view.guidanceCampaignId();
        }
        currentView = view;
        if (showingGuidanceDetails && view.campaignGuidance().isPresent()) {
            renderGuidanceDetails(view.campaignGuidance().orElseThrow());
            return;
        }
        showingGuidanceDetails = false;
        renderQuestCards(view.quests());
    }

    /** Retains compatibility for callers that have quest cards without campaign guidance. */
    public void render(List<QuestView> views) {
        render(new QuestJournalView(views, Optional.empty(), Optional.empty()));
    }

    private void renderQuestCards(List<QuestView> views) {
        inventory.clear();
        slotToQuest.clear();

        Predicate<QuestStatus> predicate = statusFilter.predicate();

        List<QuestView> filtered = views.stream()
                .filter(view -> predicate.test(view.status()))
                .sorted(Comparator.comparing(view -> view.quest().getName()))
                .toList();

        Page<QuestView> page = pagination.page(
                filtered,
                currentPage,
                MAX_QUESTS_PER_PAGE
        );

        currentPage = page.currentPage();

        for (int index = 0; index < page.entries().size(); index++) {
            QuestView view = page.entries().get(index);

            inventory.setItem(
                    index,
                    itemFactory.createQuestItem(view)
            );

            slotToQuest.put(
                    index,
                    view.quest().getId()
            );
        }

        renderNavigationBar(page);
        renderToolbar();
        currentView.campaignGuidance().ifPresent(guidance ->
                inventory.setItem(GUIDANCE_DETAILS_SLOT,
                        itemFactory.createGuidancePreviewItem(guidance)));
    }

    private void renderGuidanceDetails(CampaignGuidancePresentation guidance) {
        inventory.clear();
        slotToQuest.clear();
        List<String> lines = guidanceTextLayout.wrap(guidance, GUIDANCE_LINE_WIDTH);
        Page<String> page = guidancePagination.page(
                lines, guidancePage, GUIDANCE_LINES_PER_PAGE);
        guidancePage = page.currentPage();
        inventory.setItem(22, itemFactory.createGuidanceDetailsItem(guidance, page));
        if (page.hasNextPage()) {
            inventory.setItem(NEXT_PAGE, itemFactory.createGuidanceNavigationItem(true));
        }
        if (page.hasPreviousPage()) {
            inventory.setItem(PREVIOUS_PAGE, itemFactory.createGuidanceNavigationItem(false));
        }
        inventory.setItem(GUIDANCE_DETAILS_SLOT, itemFactory.createGuidanceBackItem());
    }

    private void renderToolbar() {
        inventory.setItem(FILTER_QUEST_SCOPE_SLOT, itemFactory.createScopeFilterItem(scopeFilter));
        inventory.setItem(FILTER_QUEST_STATUS_SLOT, itemFactory.createFilterItem(statusFilter));
    }

    private void renderNavigationBar(Page<QuestView> page) {
        if (page.hasNextPage()) {
            inventory.setItem(
                    NEXT_PAGE,
                    itemFactory.createNextPageItem()
            );
        }

        if (page.hasPreviousPage()) {
            inventory.setItem(
                    PREVIOUS_PAGE,
                    itemFactory.createPreviousPageItem()
            );
        }
    }

    private void nextPage() {
        currentPage++;
    }

    private void previousPage() {
        if (currentPage > 0) {
            currentPage--;
        }
    }

    @Override
    public void changePage(int slot) {
        if (showingGuidanceDetails) {
            changeGuidancePage(slot);
            return;
        }
        switch (slot) {
            case NEXT_PAGE -> nextPage();
            case PREVIOUS_PAGE -> previousPage();
        }
    }

    @Override
    public boolean isPageButton(int slot) {
        return slot == PREVIOUS_PAGE || slot == NEXT_PAGE;
    }

    public boolean isFilterButton(int slot) {
        return !showingGuidanceDetails && slot == FILTER_QUEST_STATUS_SLOT;
    }

    public boolean isScopeFilterButton(int slot) {
        return !showingGuidanceDetails && slot == FILTER_QUEST_SCOPE_SLOT;
    }

    public boolean isGuidanceButton(int slot) {
        return !showingGuidanceDetails && slot == GUIDANCE_DETAILS_SLOT
                && currentView.campaignGuidance().isPresent();
    }

    public boolean isGuidanceBackButton(int slot) {
        return showingGuidanceDetails && slot == GUIDANCE_DETAILS_SLOT;
    }

    public void openGuidanceDetails() {
        if (currentView.campaignGuidance().isPresent()) {
            showingGuidanceDetails = true;
            guidancePage = 0;
        }
    }

    public void closeGuidanceDetails() {
        showingGuidanceDetails = false;
    }

    public boolean isShowingGuidanceDetails() {
        return showingGuidanceDetails;
    }

    private void changeGuidancePage(int slot) {
        switch (slot) {
            case NEXT_PAGE -> guidancePage++;
            case PREVIOUS_PAGE -> guidancePage--;
            default -> {
            }
        }
    }

    public void forwardFilter() {
        currentPage = 0;
        guidancePage = 0;
        this.statusFilter = this.statusFilter.next();
    }

    public void backwardFilter() {
        currentPage = 0;
        guidancePage = 0;
        this.statusFilter = this.statusFilter.previous();
    }

    public void forwardScopeFilter() {
        currentPage = 0;
        guidancePage = 0;
        scopeFilter = scopeFilter.next();
    }

    public void backwardScopeFilter() {
        currentPage = 0;
        guidancePage = 0;
        scopeFilter = scopeFilter.previous();
    }

    public QuestScopeFilter getScopeFilter() {
        return scopeFilter;
    }

    public String getQuestForSlot(int slot) {
        return slotToQuest.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
