package io.github.kevinkowalczyk.adventara.bootstrap.config;

import com.zaxxer.hikari.HikariDataSource;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.persistence.PlacedBlockRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.persistence.CampaignLogPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DslContexts;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.WorldRepositoryJooqImpl;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.sqlite.BusyHandler;
import org.sqlite.SQLiteConnection;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;
import static org.mockito.Mockito.mock;

/**
 * The database worker and the block tracker write to the same file from two threads. These tests run against the
 * production data source and let the second writer in between a transaction's first read and its first write.
 */
class DatabaseConfigConcurrentWritesTest {

    private static final long TIMEOUT_SECONDS = 10;

    @TempDir
    Path dataFolder;

    private final ExecutorService otherThread = Executors.newSingleThreadExecutor();
    private final CountDownLatch transactionEnded = new CountDownLatch(1);
    private HikariDataSource dataSource;
    private DSLContext dsl;

    @BeforeEach
    void setUp() throws IOException {
        DatabaseConfig config = new DatabaseConfig();
        dataSource = (HikariDataSource) config.dataSource(dataFolder);
        config.flyway(dataSource).migrate();
        dsl = DslContexts.create(dataSource);
    }

    @AfterEach
    void tearDown() {
        transactionEnded.countDown();
        otherThread.close();
        dataSource.close();
    }

    @Test
    void aTransactionThatReadsBeforeItWritesSurvivesAConcurrentWriter() throws Exception {
        // Arrange
        AtomicReference<CompletableFuture<Void>> otherWrite = new AtomicReference<>();

        // Act
        try {
            dsl.transaction(() -> {
                dsl.fetchCount(table("players"));
                otherWrite.set(startOtherWriter(other -> other
                        .insertInto(table("worlds"), field("uuid", String.class))
                        .values(UUID.randomUUID().toString())
                        .execute()));
                dsl.insertInto(table("players"), field("uuid", String.class))
                        .values(UUID.randomUUID().toString())
                        .execute();
            });
        } finally {
            transactionEnded.countDown();
        }
        otherWrite.get().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        // Assert
        assertThat(dsl.fetchCount(table("players"))).isEqualTo(1);
        assertThat(dsl.fetchCount(table("worlds"))).isEqualTo(1);
    }

    @Test
    void aCampaignSaveSurvivesAPlacedBlockWriteOfTheBlockTracker() throws Exception {
        // Arrange
        UUID player = UUID.randomUUID();
        CampaignId campaign = CampaignId.of("main_story");
        WorldId world = WorldId.of(UUID.randomUUID());
        IntSet blocks = new IntOpenHashSet(List.of(1, 2, 3));
        AtomicReference<CompletableFuture<Void>> blockWrite = new AtomicReference<>();
        AtomicReference<Runnable> afterNextLookup = new AtomicReference<>();
        PlayerRepository players = new PlayerRepositoryJooqImpl(dsl);
        PlayerRepository interleaving = new PlayerRepository() {
            @Override
            public OptionalLong findId(UUID id) {
                OptionalLong found = players.findId(id);
                Runnable hook = afterNextLookup.getAndSet(null);
                if (hook != null) {
                    hook.run();
                }
                return found;
            }

            @Override
            public long getOrCreate(UUID id) {
                return players.getOrCreate(id);
            }
        };
        CampaignDaoJooqImpl campaignDao = new CampaignDaoJooqImpl(dsl, interleaving);
        campaignDao.insertInitial(player, List.of(campaign));
        CampaignLogCache logCache = new CampaignLogCache(mock(PlayerDataCache.class));
        logCache.put(CampaignLog.restore(
                new PlayerCampaignStatuses(player, Map.of(campaign, CampaignStatus.IN_PROGRESS)),
                Optional.of(campaign)));
        afterNextLookup.set(() -> blockWrite.set(startOtherWriter(other ->
                new PlacedBlockRepositoryJooqImpl(other, new WorldRepositoryJooqImpl(other))
                        .save(world, 42L, blocks))));

        // Act
        try (DatabaseWorker worker = new DatabaseWorker()) {
            CampaignLogPersistenceService service = new CampaignLogPersistenceService(
                    logCache, campaignDao, new DatabaseTransactions(dsl, worker), worker);
            worker.call(() -> {
                service.savePlayer(player);
                return null;
            });
        } finally {
            transactionEnded.countDown();
        }
        blockWrite.get().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        // Assert
        assertThat(campaignDao.getCampaignStatus(player, campaign)).contains(CampaignStatus.IN_PROGRESS);
        assertThat(campaignDao.getTrackedCampaignId(player)).contains(campaign);
        assertThat(new PlacedBlockRepositoryJooqImpl(dsl, new WorldRepositoryJooqImpl(dsl)).find(world, 42L))
                .contains(blocks);
    }

    /**
     * Starts a write on another thread and returns once that write has either finished or found the database
     * locked. A locked write is retried after {@link #transactionEnded}, so the caller's transaction never
     * waits for it.
     */
    private CompletableFuture<Void> startOtherWriter(Consumer<DSLContext> write) {
        CountDownLatch finishedOrLocked = new CountDownLatch(1);
        DSLContext other = DslContexts.create(reportingLocks(dataSource, finishedOrLocked));
        CompletableFuture<Void> done = CompletableFuture.runAsync(() -> write.accept(other), otherThread);
        done.whenComplete((result, failure) -> finishedOrLocked.countDown());
        await(finishedOrLocked);
        return done;
    }

    /** The production connections, with SQLite's busy callback telling the test that a write has to wait. */
    private DataSource reportingLocks(DataSource delegate, CountDownLatch locked) {
        BusyHandler handler = new BusyHandler() {
            @Override
            protected int callback(int previousInvocations) {
                locked.countDown();
                await(transactionEnded);
                return 1;
            }
        };
        return new DelegatingDataSource(delegate) {
            @Override
            public Connection getConnection() throws SQLException {
                Connection connection = super.getConnection();
                BusyHandler.setHandler(connection.unwrap(SQLiteConnection.class), handler);
                return connection;
            }
        };
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("The other thread did not get there in time");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
