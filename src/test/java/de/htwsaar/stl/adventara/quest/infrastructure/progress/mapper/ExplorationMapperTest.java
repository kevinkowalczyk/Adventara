package de.htwsaar.stl.adventara.quest.infrastructure.progress.mapper;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExplorationMapperTest {

    private final ExplorationMapper mapper = new ExplorationMapper();

    @Test
    void getTargetType_ShouldMapEverySupportedStructure() {
        assertThat(mapper.getTargetType(StructureType.ANCIENT_CITY))
                .as("ancient cities should advance ancient-city objectives")
                .contains(QuestTargetType.ANCIENT_CITY);
        assertThat(mapper.getTargetType(StructureType.VILLAGE))
                .as("villages should advance village objectives")
                .contains(QuestTargetType.VILLAGE);
    }

    @Test
    void getTargetType_ShouldReturnEmptyForMissingStructureType() {
        assertThat(mapper.getTargetType(null))
                .as("an absent structure type must not create unrelated quest progress")
                .isEmpty();
    }
}
