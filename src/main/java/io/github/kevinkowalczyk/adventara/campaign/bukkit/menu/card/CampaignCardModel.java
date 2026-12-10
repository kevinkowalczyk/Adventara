package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignOverviewEntry;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Bukkit-free, display-ready campaign card with a vanilla icon key. */
public record CampaignCardModel(
        CampaignId campaignId,
        String title,
        CampaignStatus status,
        String iconKey,
        List<String> teaserLines,
        int completedQuestCount,
        int totalQuestCount,
        String progressLabel,
        Optional<String> nextLabel,
        List<String> requirementLines,
        boolean tracked
) {

    private static final int TEASER_WIDTH = 32;
    private static final int TEASER_LINES = 2;

    public CampaignCardModel {
        Objects.requireNonNull(campaignId, "campaignId");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(iconKey, "iconKey");
        Objects.requireNonNull(teaserLines, "teaserLines");
        Objects.requireNonNull(progressLabel, "progressLabel");
        Objects.requireNonNull(nextLabel, "nextLabel");
        Objects.requireNonNull(requirementLines, "requirementLines");
        teaserLines = List.copyOf(teaserLines);
        requirementLines = List.copyOf(requirementLines);
        if (completedQuestCount < 0 || totalQuestCount < completedQuestCount) {
            throw new IllegalArgumentException("quest counts must be non-negative and ordered");
        }
    }

    public static CampaignCardModel from(CampaignOverviewEntry entry) {
        Objects.requireNonNull(entry, "entry");
        List<String> requirements = entry.unmetRequirements().stream()
                .map(CampaignMenuTexts::requirementLine)
                .toList();
        Optional<String> next = entry.tracked()
                ? entry.nextGuidanceStep().map(CampaignMenuTexts.NEXT_PREFIX::concat)
                : Optional.empty();
        return new CampaignCardModel(
                entry.campaignId(),
                entry.name(),
                entry.status(),
                iconKeyFor(entry.status()),
                teaser(entry.description()),
                entry.completedQuestCount(),
                entry.totalQuestCount(),
                CampaignMenuTexts.progressLabel(entry.completedQuestCount(), entry.totalQuestCount()),
                next,
                requirements,
                entry.tracked());
    }

    public static String iconKeyFor(CampaignStatus status) {
        return switch (Objects.requireNonNull(status, "status")) {
            case IN_PROGRESS -> "minecraft:compass";
            case AVAILABLE -> "minecraft:writable_book";
            case COMPLETED -> "minecraft:emerald";
            case LOCKED -> "minecraft:gray_stained_glass_pane";
        };
    }

    private static List<String> teaser(String description) {
        String normalized = description.strip().replaceAll("\\s+", " ");
        if (normalized.isEmpty()) {
            return List.of();
        }

        String[] words = normalized.split(" ");
        List<String> lines = new ArrayList<>(TEASER_LINES);
        StringBuilder line = new StringBuilder();
        int nextWord = 0;
        while (nextWord < words.length && lines.size() < TEASER_LINES) {
            String word = words[nextWord];
            if (line.isEmpty()) {
                line.append(truncateWord(word));
                nextWord++;
            } else if (line.length() + word.length() + 1 <= TEASER_WIDTH) {
                line.append(' ').append(word);
                nextWord++;
            } else {
                lines.add(line.toString());
                line.setLength(0);
            }
        }
        if (!line.isEmpty() && lines.size() < TEASER_LINES) {
            lines.add(line.toString());
        }
        if (nextWord < words.length && !lines.isEmpty()) {
            int last = lines.size() - 1;
            lines.set(last, ellipsize(lines.get(last)));
        }
        return List.copyOf(lines);
    }

    private static String truncateWord(String word) {
        return word.length() <= TEASER_WIDTH
                ? word : word.substring(0, TEASER_WIDTH - 1) + "…";
    }

    private static String ellipsize(String line) {
        if (line.endsWith("…")) {
            return line;
        }
        if (line.length() < TEASER_WIDTH) {
            return line + "…";
        }
        return line.substring(0, TEASER_WIDTH - 1) + "…";
    }
}
