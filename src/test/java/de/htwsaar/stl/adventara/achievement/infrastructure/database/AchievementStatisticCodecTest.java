package de.htwsaar.stl.adventara.achievement.infrastructure.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import org.junit.jupiter.api.Test;

class AchievementStatisticCodecTest {
    @Test
    void codec_ShouldKeepHistoricalDatabaseTypesAndWildcardSpelling() {
        var block = AchievementStatisticCodec.decode("BLOCK_BROKEN", "WOOD");
        var entity = AchievementStatisticCodec.decode("ENTITY_KILLED", "GOBLIN");
        var total = AchievementStatisticCodec.decode("BLOCK_BROKEN", "*");
        assertThat(block.type()).isEqualTo(ActionStatisticType.BLOCK_BROKEN);
        assertThat(block.target()).isEqualTo(new AchievementTarget.Block(QuestTargetType.WOOD));
        assertThat(entity.target()).isEqualTo(new AchievementTarget.Entity(QuestTargetType.GOBLIN));
        assertThat(total.target()).isSameAs(AchievementTarget.All.INSTANCE);
        assertThat(AchievementStatisticCodec.encodeTarget(block.target())).isEqualTo("WOOD");
        assertThat(AchievementStatisticCodec.encodeTarget(entity.target())).isEqualTo("GOBLIN");
        assertThat(AchievementStatisticCodec.encodeTarget(total.target())).isEqualTo("*");
    }

    @Test
    void decode_ShouldRejectDerivedStatisticsAndWrongActionTargetKinds() {
        assertThatThrownBy(() -> AchievementStatisticCodec.decode("SKILL_LEVEL", "MINING"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKILL_LEVEL/MINING");
        assertThatThrownBy(() -> AchievementStatisticCodec.decode("BLOCK_BROKEN", "GOBLIN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BLOCK_BROKEN/GOBLIN");
    }
}
