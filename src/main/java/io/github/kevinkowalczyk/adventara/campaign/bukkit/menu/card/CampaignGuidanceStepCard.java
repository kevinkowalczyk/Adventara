package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceObjective;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Bukkit-free card content for one structured guidance action. */
public record CampaignGuidanceStepCard(
        QuestId questId,
        CampaignGuidanceAction action,
        String iconKey,
        String title,
        List<CampaignGuidanceObjectiveCard> objectives,
        boolean glint,
        Optional<GuidanceLocation> location,
        Optional<String> locationLabel
) {

    public CampaignGuidanceStepCard {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(iconKey, "iconKey");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(objectives, "objectives");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(locationLabel, "locationLabel");
        objectives = List.copyOf(objectives);
    }

    /** Maps the action to its vanilla icon, copy and optional waypoint target. */
    public static CampaignGuidanceStepCard from(CampaignGuidanceStep step) {
        Objects.requireNonNull(step, "step");
        String iconKey = switch (step.action()) {
            case CLAIM_REWARD -> "minecraft:chest";
            case ACCEPT_FROM_JOURNAL -> "minecraft:writable_book";
            case TRACK_OBJECTIVES -> "minecraft:compass";
            case UNLOCK_AT_NPC, ACCEPT_AT_NPC, ACCEPT_IN_DIALOGUE ->
                    "minecraft:villager_spawn_egg";
        };
        String title = CampaignMenuTexts.stepTitle(
                step.action(), step.questName(),
                step.contact().map(CampaignGuidanceContact::displayName).orElse("the quest giver"));
        List<CampaignGuidanceObjectiveCard> objectives = step.objectives().stream()
                .map(CampaignGuidanceObjectiveCard::from)
                .toList();
        Optional<CampaignGuidanceContact> locatedContact = step.contact()
                .filter(contact -> contact.location().isPresent());
        Optional<GuidanceLocation> contactLocation = locatedContact
                .flatMap(CampaignGuidanceContact::location);
        Optional<GuidanceLocation> areaLocation = step.objectives().stream()
                    .filter(objective -> objective.current() < objective.required())
                    .map(CampaignGuidanceObjective::area)
                    .flatMap(Optional::stream)
                    .findFirst();
        Optional<GuidanceLocation> location = contactLocation.or(() -> areaLocation);
        Optional<String> locationLabel = locatedContact
                .map(CampaignGuidanceContact::displayName)
                .or(() -> step.objectives().stream()
                        .filter(objective -> objective.current() < objective.required())
                        .filter(objective -> objective.area().isPresent())
                        .map(CampaignGuidanceObjective::title)
                        .findFirst());
        return new CampaignGuidanceStepCard(
                step.questId(), step.action(), iconKey, title, objectives,
                step.action() == CampaignGuidanceAction.CLAIM_REWARD, location, locationLabel);
    }
}
