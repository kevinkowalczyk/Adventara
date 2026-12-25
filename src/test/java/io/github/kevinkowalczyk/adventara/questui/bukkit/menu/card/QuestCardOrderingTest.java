package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestCardOrderingTest {

    private static final CampaignSummary PROLOGUE = new CampaignSummary(
            CampaignId.of("prologue"), "Arrival", 0, List.of(QuestId.of("harvest"), QuestId.of("firewood")));
    private static final CampaignSummary ALARM = new CampaignSummary(
            CampaignId.of("alarm"), "Alarm", 1, List.of(QuestId.of("timber"), QuestId.of("defend")));

    @Nested
    class Comparator {

        @Test
        void putsReadyBeforeActiveThenTrackedCampaignThenStoryOrderThenName() {
            // Arrange
            List<QuestCardOrdering.Entry> entries = new ArrayList<>(List.of(
                    entry("zeta_side", QuestStatus.ACTIVE, Optional.empty()),
                    entry("alpha_side", QuestStatus.ACTIVE, Optional.empty()),
                    entry("firewood", QuestStatus.ACTIVE, Optional.of(PROLOGUE)),
                    entry("defend", QuestStatus.ACTIVE, Optional.of(ALARM)),
                    entry("timber", QuestStatus.ACTIVE, Optional.of(ALARM)),
                    entry("harvest", QuestStatus.ACTIVE, Optional.of(PROLOGUE)),
                    entry("ready_side", QuestStatus.READY, Optional.empty())));

            // Act
            entries.sort(QuestCardOrdering.comparator(Optional.of(CampaignId.of("alarm"))));

            // Assert
            assertThat(entries).extracting(entry -> entry.view().quest().id()).containsExactly(
                    QuestId.of("ready_side"), QuestId.of("timber"), QuestId.of("defend"), QuestId.of("harvest"), QuestId.of("firewood"), QuestId.of("alpha_side"), QuestId.of("zeta_side"));
        }

        @Test
        void followsConfiguredCampaignOrderWithoutTrackedCampaign() {
            // Arrange
            List<QuestCardOrdering.Entry> entries = new ArrayList<>(List.of(
                    entry("defend", QuestStatus.UNLOCKED, Optional.of(ALARM)),
                    entry("harvest", QuestStatus.UNLOCKED, Optional.of(PROLOGUE))));

            // Act
            entries.sort(QuestCardOrdering.comparator(Optional.empty()));

            // Assert
            assertThat(entries).extracting(entry -> entry.view().quest().id()).containsExactly(QuestId.of("harvest"), QuestId.of("defend"));
        }
    }

    private static QuestCardOrdering.Entry entry(String id, QuestStatus status, Optional<CampaignSummary> campaign) {
        Quest quest = Quest.builder().id(QuestId.of(id)).name(id).build();
        return new QuestCardOrdering.Entry(new QuestView(quest, status, Map.of(),
                new RequirementContext(Set.of(), List.of(), Optional.empty()), Map.of()), campaign);
    }
}
