package io.github.kevinkowalczyk.adventara.testsupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TestDatabaseTest {

    @Nested
    class InMemory {

        @Test
        void startsWithEveryMigrationApplied() {
            // Arrange
            try (TestDatabase database = TestDatabase.inMemory()) {

                // Act
                int players = database.count("players");
                int migrations = database.count("flyway_schema_history");

                // Assert
                assertThat(players).isZero();
                assertThat(migrations).isPositive();
            }
        }

        @Test
        void neverSharesRowsWithAnotherDatabase() {
            // Arrange
            try (TestDatabase first = TestDatabase.inMemory(); TestDatabase second = TestDatabase.inMemory()) {

                // Act
                first.dsl().execute("INSERT INTO players (uuid) VALUES ('00000000-0000-0000-0000-000000000001')");

                // Assert
                assertThat(first.count("players")).isEqualTo(1);
                assertThat(second.count("players")).isZero();
            }
        }

        @Test
        void enforcesForeignKeys() {
            // Arrange
            try (TestDatabase database = TestDatabase.inMemory()) {

                // Act & Assert
                assertThatThrownBy(() -> database.dsl().execute(
                        "INSERT INTO skills (player_id, skill_type, current_level, current_experience)"
                                + " VALUES (999, 'MINING', 1, 0)"))
                        .isInstanceOf(DataAccessException.class);
            }
        }
    }

    @Nested
    class PooledFile {

        @Test
        void startsWithEveryMigrationApplied(@TempDir Path directory) {
            // Arrange
            try (TestDatabase database = TestDatabase.pooledFile(directory)) {

                // Act
                database.dsl().execute("INSERT INTO players (uuid) VALUES ('00000000-0000-0000-0000-000000000001')");

                // Assert
                assertThat(database.count("players")).isEqualTo(1);
                assertThat(database.count("flyway_schema_history")).isPositive();
            }
        }
    }
}
