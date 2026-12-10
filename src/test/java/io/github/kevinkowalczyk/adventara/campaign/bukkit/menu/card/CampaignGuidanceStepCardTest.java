package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceObjective;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CampaignGuidanceStepCardTest {

    @Test
    void from_ShouldMapEachActionToBukkitFreeIconAndTitle() {
        assertAction(CampaignGuidanceAction.CLAIM_REWARD, "minecraft:chest",
                "Claim rewards of Timber", true);
        assertAction(CampaignGuidanceAction.ACCEPT_FROM_JOURNAL, "minecraft:writable_book",
                "Accept Timber", false);
        assertAction(CampaignGuidanceAction.TRACK_OBJECTIVES, "minecraft:compass", "Timber", false);
        assertAction(CampaignGuidanceAction.UNLOCK_AT_NPC, "minecraft:villager_spawn_egg",
                "Talk to Farmer to accept Timber", false);
        assertAction(CampaignGuidanceAction.ACCEPT_AT_NPC, "minecraft:villager_spawn_egg",
                "Talk to Farmer to accept Timber", false);
        assertAction(CampaignGuidanceAction.ACCEPT_IN_DIALOGUE, "minecraft:villager_spawn_egg",
                "Talk to Farmer to accept Timber in dialogue", false);
    }

    @Test
    void from_ShouldSelectFirstIncompleteAreaAndPreserveObjectiveProgress() {
        GuidanceLocation completedArea = new GuidanceLocation("world", 1, 0, 1);
        GuidanceLocation currentArea = new GuidanceLocation("world", 12, 0, -4);
        CampaignGuidanceStepCard card = CampaignGuidanceStepCard.from(new CampaignGuidanceStep(
                QuestId.of("hunt"), "Hunt", CampaignGuidanceAction.TRACK_OBJECTIVES,
                Optional.empty(), List.of(
                        new CampaignGuidanceObjective(ObjectiveKey.of("first"), "First", 3, 3,
                                Optional.of(completedArea)),
                        new CampaignGuidanceObjective(ObjectiveKey.of("second"), "Second", 1, 4,
                                Optional.of(currentArea)),
                        new CampaignGuidanceObjective(ObjectiveKey.of("third"), "Third", 0, 2,
                                Optional.of(new GuidanceLocation("world", 30, 0, 30))))));

        assertThat(card.location()).contains(currentArea);
        assertThat(card.locationLabel()).contains("Second");
        assertThat(card.objectives()).extracting(CampaignGuidanceObjectiveCard::current)
                .containsExactly(3, 1, 0);
        assertThat(card.objectives()).extracting(CampaignGuidanceObjectiveCard::required)
                .containsExactly(3, 4, 2);
    }

    @Test
    void from_ShouldPreferContactLocationAndName() {
        GuidanceLocation contactLocation = new GuidanceLocation("village", 42, 64, 18);
        CampaignGuidanceStepCard card = CampaignGuidanceStepCard.from(new CampaignGuidanceStep(
                QuestId.of("quest"), "Quest", CampaignGuidanceAction.ACCEPT_AT_NPC,
                Optional.of(new CampaignGuidanceContact(
                        NpcId.of("farmer"), "Farmer Elin", Optional.of(contactLocation))),
                List.of()));

        assertThat(card.location()).contains(contactLocation);
        assertThat(card.locationLabel()).contains("Farmer Elin");
    }

    private void assertAction(
            CampaignGuidanceAction action,
            String iconKey,
            String title,
            boolean glint
    ) {
        CampaignGuidanceStepCard card = CampaignGuidanceStepCard.from(new CampaignGuidanceStep(
                QuestId.of("quest"), "Timber", action,
                Optional.of(new CampaignGuidanceContact(NpcId.of("farmer"), "Farmer")), List.of()));

        assertThat(card.iconKey()).isEqualTo(iconKey);
        assertThat(card.title()).isEqualTo(title);
        assertThat(card.glint()).isEqualTo(glint);
    }
}
