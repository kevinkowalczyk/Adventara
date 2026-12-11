package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class EncounterDefinitionRepositoryTest extends DatabaseIntegrationTest {
    @Autowired
    private EncounterDefinitionRepository repository;

    @Test
    void upsert_ShouldCreateAndResolveGeneratedId() {
        // Arrange
        var definition = new EncounterDefinitionRecord("farmer_rescue");
        // Act
        long id = repository.upsert(definition);
        // Assert
        assertThat(id).isPositive();
        assertThat(repository.findEncounterById(EncounterId.of(definition.definitionKey()))).hasValue(id);
        assertThat(repository.getIdsWithNames()).containsExactlyEntriesOf(
                Map.of(id, EncounterId.of(definition.definitionKey())));
    }

    @Test
    void upsert_ShouldPreserveIdentityAndAvoidDuplicateRows() {
        // Arrange
        var definition = new EncounterDefinitionRecord("farmer_rescue");
        long firstId = repository.upsert(definition);
        // Act
        long repeatedId = repository.upsert(definition);
        // Assert
        assertThat(repeatedId).isEqualTo(firstId);
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isOne();
    }

    @Test
    void getIdsWithNames_ShouldReturnAllDefinitionsAsImmutableSnapshot() {
        // Arrange
        long firstId = repository.upsert(new EncounterDefinitionRecord("farmer_rescue"));
        long secondId = repository.upsert(new EncounterDefinitionRecord("guard_rescue"));
        // Act
        Map<Long, EncounterId> definitions = repository.getIdsWithNames();
        repository.upsert(new EncounterDefinitionRecord("later_rescue"));
        // Assert
        assertThat(definitions).containsExactlyInAnyOrderEntriesOf(
                Map.of(firstId, EncounterId.of("farmer_rescue"), secondId, EncounterId.of("guard_rescue")));
        assertThatThrownBy(() -> definitions.clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void reads_ShouldReturnEmptyCatalogueWithoutCreatingRows() {
        // Arrange
        // Act
        var missing = repository.findEncounterById(EncounterId.of("missing"));
        var definitions = repository.getIdsWithNames();
        // Assert
        assertThat(missing).isEmpty();
        assertThat(definitions).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isZero();
    }

    @Test
    void upsert_ShouldTreatSqlCharactersAsLiteralKey() {
        // Arrange
        var definition = new EncounterDefinitionRecord("farmer's rescue; DROP TABLE players; --");
        // Act
        long id = repository.upsert(definition);
        // Assert
        assertThat(repository.findEncounterById(EncounterId.of(definition.definitionKey()))).hasValue(id);
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    void upsert_ShouldReportDefinitionKeyWhenDatabaseDoesNotCreateRow() {
        // Arrange
        var definition = new EncounterDefinitionRecord("farmer_rescue");
        dsl.execute("""
                CREATE TRIGGER ignore_encounter_definition BEFORE INSERT ON encounter_definitions
                BEGIN SELECT RAISE(IGNORE); END
                """);
        try {
            // Act / Assert
            assertThatThrownBy(() -> repository.upsert(definition))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Encounter definition was not created: farmer_rescue");
            assertThat(repository.findEncounterById(EncounterId.of(definition.definitionKey()))).isEmpty();
        } finally {
            dsl.execute("DROP TRIGGER ignore_encounter_definition");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t\n"})
    void definition_ShouldRejectBlankKeys(String key) {
        // Arrange
        // Act / Assert
        assertThatThrownBy(() -> new EncounterDefinitionRecord(key))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isZero();
    }

    @Test
    void nullArguments_ShouldBeRejectedBeforeWrites() {
        // Arrange
        // Act / Assert
        assertThatThrownBy(() -> repository.upsert(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.findEncounterById(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EncounterDefinitionRecord(null))
                .isInstanceOf(NullPointerException.class);
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isZero();
    }
}
