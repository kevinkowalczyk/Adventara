package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignEntryView;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.apache.commons.text.WordUtils;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

@org.springframework.stereotype.Component
public class CampaignItemFactory {

    private static final int MAX_DESCRIPTION_WIDTH = 30;

    public ItemStack createCampaignItem(CampaignEntryView campaign) {
        ItemStack item = new ItemStack(materialFor(campaign.status()));
        ItemMeta meta = item.getItemMeta();

        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.displayName(text(campaign.name(), colorFor(campaign.status())));
        meta.lore(buildLore(campaign));
        if (campaign.tracked()) {
            meta.setEnchantmentGlintOverride(true);
        }

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createSectionHeader(CampaignStatus status, int campaignCount) {
        ItemStack item = new ItemStack(headerMaterialFor(status));
        ItemMeta meta = item.getItemMeta();

        meta.displayName(text(GuiTextFormat.formatEnumName(status.name()), colorFor(status)));
        meta.lore(List.of(text(campaignCount + " Campaign(s)", NamedTextColor.GRAY)));
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createPreviousPageItem() {
        return namedItem(Material.ARROW, "Previous Page", NamedTextColor.YELLOW);
    }

    public ItemStack createNextPageItem() {
        return namedItem(Material.ARROW, "Next Page", NamedTextColor.YELLOW);
    }

    public ItemStack createPageItem(int currentPage, int pageCount) {
        ItemStack item = namedItem(Material.PAPER, "Page " + currentPage + " / " + pageCount,
                NamedTextColor.GOLD);
        ItemMeta meta = item.getItemMeta();
        meta.lore(List.of(text("Campaigns are ordered by group.", NamedTextColor.GRAY)));
        item.setItemMeta(meta);
        return item;
    }

    /** Creates the short guidance preview shown beside campaign cards. */
    public ItemStack createNextStepsItem(CampaignGuidancePresentation guidance) {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text(guidance.heading(), NamedTextColor.GOLD));
        List<Component> lore = limitedLines(
                wrappedText(guidance.statusText(), NamedTextColor.GRAY), 2
        );
        guidance.highlightedStep().ifPresent(step -> {
            lore.add(Component.empty());
            lore.add(text("Highlighted:", NamedTextColor.YELLOW));
            List<Component> fullPreview = wrappedText(step, NamedTextColor.WHITE);
            List<Component> preview = limitedLines(fullPreview, 3);
            lore.addAll(preview);
            if (fullPreview.size() > preview.size()) {
                lore.add(text("…", NamedTextColor.GRAY));
            }
        });
        lore.add(Component.empty());
        lore.add(text("Click to view all steps", NamedTextColor.YELLOW));
        meta.lore(List.copyOf(lore));
        item.setItemMeta(meta);
        return item;
    }

    /** Creates the detail view's heading and state message. */
    public ItemStack createGuidanceHeader(CampaignGuidancePresentation guidance) {
        ItemStack item = new ItemStack(Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text(guidance.heading(), NamedTextColor.GOLD));
        meta.lore(wrappedText(guidance.statusText(), NamedTextColor.GRAY));
        item.setItemMeta(meta);
        return item;
    }

    /** Creates one bounded page of already wrapped guidance lines. */
    public ItemStack createGuidanceDetailsItem(List<String> lines) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text("Guidance details", NamedTextColor.GOLD));
        meta.lore(lines.stream().map(line -> text(line, NamedTextColor.WHITE)).toList());
        item.setItemMeta(meta);
        return item;
    }

    /** Creates the control that returns to the campaign cards. */
    public ItemStack createBackToCampaignsItem() {
        return namedItem(Material.ARROW, "Back to Campaigns", NamedTextColor.YELLOW);
    }

    /** Creates the guidance-specific current page indicator. */
    public ItemStack createGuidancePageItem(int currentPage, int pageCount) {
        ItemStack item = namedItem(Material.PAPER, "Page " + currentPage + " / " + pageCount,
                NamedTextColor.GOLD);
        ItemMeta meta = item.getItemMeta();
        meta.lore(List.of(text("Next steps continue in order.", NamedTextColor.GRAY)));
        item.setItemMeta(meta);
        return item;
    }

    /** Builds the bounded summary shown when browsing a campaign. */
    private List<Component> buildLore(CampaignEntryView campaign) {
        List<Component> lore = new ArrayList<>();

        if (!campaign.description().isBlank()) {
            lore.addAll(getDescriptionText(campaign.description()));
            lore.add(Component.empty());
        }

        lore.add(text("Status: ", NamedTextColor.GRAY)
                .append(text(GuiTextFormat.formatEnumName(campaign.status().name()),
                        colorFor(campaign.status()))));
        lore.add(text("Quests: ", NamedTextColor.GRAY)
                .append(text(Integer.toString(campaign.questCount()), NamedTextColor.AQUA)));

        if (campaign.tracked()) {
            lore.add(Component.empty());
            lore.add(text("✓ Currently tracked", NamedTextColor.GREEN));
        } else if (campaign.status() == CampaignStatus.IN_PROGRESS) {
            lore.add(Component.empty());
            lore.add(text("Left click to track", NamedTextColor.YELLOW));
        } else if (campaign.status() == CampaignStatus.AVAILABLE) {
            lore.add(Component.empty());
            lore.add(text("Left click to start", NamedTextColor.YELLOW));
        }

        if (!campaign.unmetRequirements().isEmpty()) {
            lore.add(Component.empty());
            lore.add(text("Still required:", NamedTextColor.RED));
            campaign.unmetRequirements().forEach(requirement ->
                    lore.add(text("• " + requirement, NamedTextColor.DARK_RED)));
        }

        return List.copyOf(lore);
    }

    /** Wraps a campaign description into separately readable lore lines. */
    private List<Component> getDescriptionText(String description) {
        List<Component> componentList = new ArrayList<>();

        componentList.add(Component.text("Description:", NamedTextColor.GOLD));

        String wrapped = WordUtils.wrap(
                description,
                MAX_DESCRIPTION_WIDTH
        );

        for (String line : wrapped.split("\\R")) {
            componentList.add(
                    Component.text(line, NamedTextColor.GRAY));
        }

        return componentList;
    }

    /** Wraps preview text and splits long names so their complete value remains readable. */
    private List<Component> wrappedText(String value, NamedTextColor color) {
        List<Component> lines = new ArrayList<>();
        for (String line : WordUtils.wrap(value, MAX_DESCRIPTION_WIDTH, "\n", true)
                .split("\\R")) {
            lines.add(text(line, color));
        }
        return lines;
    }

    /** Keeps the summary preview short while leaving the full text available on the detail page. */
    private List<Component> limitedLines(List<Component> lines, int maxLines) {
        return new ArrayList<>(lines.subList(0, Math.min(lines.size(), maxLines)));
    }

    /** Creates a simple named navigation item. */
    private ItemStack namedItem(Material material, String name, NamedTextColor color) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text(name, color));
        item.setItemMeta(meta);
        return item;
    }

    /** Applies the menu's consistent non-italic text style. */
    private Component text(String value, NamedTextColor color) {
        return Component.text(value, color).decoration(TextDecoration.ITALIC, false);
    }

    /** Selects the campaign item material associated with its status. */
    private Material materialFor(CampaignStatus status) {
        return switch (status) {
            case LOCKED -> Material.IRON_DOOR;
            case AVAILABLE -> Material.WRITABLE_BOOK;
            case IN_PROGRESS -> Material.COMPASS;
            case COMPLETED -> Material.EMERALD;
        };
    }

    /** Selects the row header material associated with its status. */
    private Material headerMaterialFor(CampaignStatus status) {
        return switch (status) {
            case LOCKED -> Material.RED_STAINED_GLASS_PANE;
            case AVAILABLE -> Material.YELLOW_STAINED_GLASS_PANE;
            case IN_PROGRESS -> Material.LIME_STAINED_GLASS_PANE;
            case COMPLETED -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
        };
    }

    /** Selects the text color associated with a campaign status. */
    private NamedTextColor colorFor(CampaignStatus status) {
        return switch (status) {
            case LOCKED -> NamedTextColor.RED;
            case AVAILABLE -> NamedTextColor.YELLOW;
            case IN_PROGRESS -> NamedTextColor.GREEN;
            case COMPLETED -> NamedTextColor.AQUA;
        };
    }
}
