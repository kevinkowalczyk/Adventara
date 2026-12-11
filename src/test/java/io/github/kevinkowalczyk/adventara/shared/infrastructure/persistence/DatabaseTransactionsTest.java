package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.exception.DataAccessException;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class DatabaseTransactionsTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DatabaseWorker worker = DatabaseWorkers.inline();
    private final DatabaseTransactions transactions = new DatabaseTransactions(database.dsl(), worker);

    @Nested
    class InTransaction {

        @Test
        void commitsTheWritesWhenTheWorkReturns() {
            // Arrange
            DSLContext dsl = database.dsl();

            // Act
            onDatabaseThread(() -> transactions.inTransaction(() -> {
                insertPlayer(dsl);
                insertPlayer(dsl);
            }));

            // Assert
            assertThat(database.count("players")).isEqualTo(2);
        }

        @Test
        void rollsBackEveryWriteWhenTheWorkThrowsAndRethrowsTheFailure() {
            // Arrange
            DSLContext dsl = database.dsl();
            DataAccessException failure = new DataAccessException("second write failed");

            // Act
            Throwable thrown = catchThrowable(() -> onDatabaseThread(() -> transactions.inTransaction(() -> {
                insertPlayer(dsl);
                throw failure;
            })));

            // Assert
            assertThat(thrown).isSameAs(failure);
            assertThat(database.count("players")).isZero();
        }

        @Test
        void aWriteAfterAFailedTransactionCommitsOnItsOwn() {
            // Arrange
            DSLContext dsl = database.dsl();
            onDatabaseThread(() -> catchThrowable(() -> transactions.inTransaction(() -> {
                insertPlayer(dsl);
                throw new IllegalStateException("abort");
            })));

            // Act
            onDatabaseThread(() -> insertPlayer(dsl));

            // Assert
            assertThat(database.count("players")).isEqualTo(1);
        }

        @Test
        void aFailedInnerTransactionRollsBackOnlyItsOwnWrites() {
            // Arrange
            DSLContext dsl = database.dsl();

            // Act
            onDatabaseThread(() -> transactions.inTransaction(() -> {
                insertPlayer(dsl);
                catchThrowable(() -> transactions.inTransaction(() -> {
                    insertPlayer(dsl);
                    throw new IllegalStateException("inner failure");
                }));
            }));

            // Assert
            assertThat(database.count("players"))
                    .as("the outer write is kept, the inner write is rolled back")
                    .isEqualTo(1);
        }
    }

    @Nested
    class ThreadRule {

        @Test
        void rejectsATransactionStartedOffTheDatabaseThread() {
            // Arrange
            DSLContext dsl = database.dsl();

            // Act & Assert
            assertThatThrownBy(() -> transactions.inTransaction(() -> insertPlayer(dsl)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("database thread");
            assertThat(database.count("players")).isZero();
        }
    }

    private void onDatabaseThread(Runnable work) {
        worker.call(() -> {
            work.run();
            return null;
        });
    }

    private static void insertPlayer(DSLContext dsl) {
        dsl.insertInto(DSL.table("players"), DSL.field("uuid"))
                .values(UUID.randomUUID().toString())
                .execute();
    }
}
