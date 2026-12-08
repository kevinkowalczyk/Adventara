package io.github.kevinkowalczyk.adventara.quest.bukkit.menu;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Optional;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuestDisplayNameResolverTest {

    private static final QuestId REQUIRED_QUEST_KEY = QuestId.of("earlier_quest");
    private static final String REQUIRED_QUEST_NAME = "An Earlier Quest";
    private static final int REQUIRED_LEVEL = 3;

    @Test
    void resolveRequirement_ShouldUseQuestDisplayNameForTypedQuestRequirement() {
        QuestCatalogQuery quests = mock(QuestCatalogQuery.class);
        Quest requiredQuest = Quest.builder()
                .name(REQUIRED_QUEST_NAME)
                .build();
        when(quests.getQuest(REQUIRED_QUEST_KEY)).thenReturn(Optional.of(requiredQuest));

        String displayName = new QuestDisplayNameResolver(quests)
                .resolveRequirement(new CompletedQuestRequirement(REQUIRED_QUEST_KEY));

        assertThat(displayName).isEqualTo("Quest: " + REQUIRED_QUEST_NAME);
    }

    @Test
    void resolveRequirement_ShouldFormatTypedSkillRequirement() {
        String displayName = new QuestDisplayNameResolver(mock(QuestCatalogQuery.class))
                .resolveRequirement(new SkillLevelRequirement(SkillType.WOODCUTTING, REQUIRED_LEVEL));

        assertThat(displayName).isEqualTo("Woodcutting Level: " + REQUIRED_LEVEL);
    }
}
