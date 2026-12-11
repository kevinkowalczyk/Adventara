package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Map;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** DAO test for the encounter definition catalogue: real SQLite, a fresh database per test, no Spring. */
class EncounterDefinitionRepositoryTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DSLContext dsl = database.dsl();
    private final EncounterDefinitionRepository repository = new TestDaos(database).encounterDefinitions;

    @Nested
    class Upsert {

        @Test
        void createsAndResolvesTheGeneratedId() {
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
        void preservesIdentityAndAvoidsDuplicateRows() {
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
        void treatsSqlCharactersInTheKeyAsLiteralText() {
            // Arrange
            var definition = new EncounterDefinitionRecord("farmer's rescue; DROP TABLE players; --");

            // Act
            long id = repository.upsert(definition);

            // Assert
            assertThat(repository.findEncounterById(EncounterId.of(definition.definitionKey()))).hasValue(id);
            assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
        }

        @Test
        void reportsTheDefinitionKeyWhenTheDatabaseDoesNotCreateARow() {
            // Arrange
            var definition = new EncounterDefinitionRecord("farmer_rescue");
            dsl.execute("""
                    CREATE TRIGGER ignore_encounter_definition BEFORE INSERT ON encounter_definitions
                    BEGIN SELECT RAISE(IGNORE); END
                    """);

            // Act & Assert
            assertThatThrownBy(() -> repository.upsert(definition))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Encounter definition was not created: farmer_rescue");
            assertThat(repository.findEncounterById(EncounterId.of(definition.definitionKey()))).isEmpty();
        }

        @Test
        void rejectsNullBeforeWriting() {
            // Arrange
            // Act & Assert
            assertThatThrownBy(() -> repository.upsert(null))
                    .isInstanceOf(NullPointerException.class);
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isZero();
        }
    }

    @Nested
    class FindEncounterById {

        @Test
        void returnsEmptyWithoutCreatingRows() {
            // Arrange
            // Act
            var missing = repository.findEncounterById(EncounterId.of("missing"));

            // Assert
            assertThat(missing).isEmpty();
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isZero();
        }

        @Test
        void rejectsNullBeforeQuerying() {
            // Arrange
            // Act & Assert
            assertThatThrownBy(() -> repository.findEncounterById(null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class GetIdsWithNames {

        @Test
        void returnsEveryDefinitionAsAnImmutableSnapshot() {
            // Arrange
            long firstId = repository.upsert(new EncounterDefinitionRecord("farmer_rescue"));
            long secondId = repository.upsert(new EncounterDefinitionRecord("guard_rescue"));
            Map<Long, EncounterId> definitions = repository.getIdsWithNames();

            // Act
            repository.upsert(new EncounterDefinitionRecord("later_rescue"));

            // Assert
            assertThat(definitions).containsExactlyInAnyOrderEntriesOf(
                    Map.of(firstId, EncounterId.of("farmer_rescue"), secondId, EncounterId.of("guard_rescue")));
            assertThatThrownBy(() -> definitions.clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void returnsAnEmptyCatalogueWhenNothingIsDefined() {
            // Arrange
            // Act
            var definitions = repository.getIdsWithNames();

            // Assert
            assertThat(definitions).isEmpty();
        }
    }

    @Nested
    class DefinitionRecord {

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t\n"})
        void rejectsBlankKeys(String key) {
            // Arrange
            // Act & Assert
            assertThatThrownBy(() -> new EncounterDefinitionRecord(key))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isZero();
        }

        @Test
        void rejectsNullKey() {
            // Arrange
            // Act & Assert
            assertThatThrownBy(() -> new EncounterDefinitionRecord(null))
                    .isInstanceOf(NullPointerException.class);
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isZero();
        }
    }
}
