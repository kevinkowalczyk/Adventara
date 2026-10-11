package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.WorldRepositoryJooqImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.database.CampaignDaoJooqImpl;
import de.htwsaar.stl.adventara.exploration.infrastructure.database.ExplorationDaoJooqImpl;
import de.htwsaar.stl.adventara.npc.application.service.NpcCatalogQueryService;
import de.htwsaar.stl.adventara.npc.infrastructure.definition.InMemoryNpcDefinitionSource;
import de.htwsaar.stl.adventara.playerdata.persistence.PlayerRepositoryJooqImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestsDefinitionRepositoryJooqImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.database.QuestProgressDaoJooqImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDaoJooqImpl;
import de.htwsaar.stl.adventara.skills.infrastructure.database.SkillsDaoJooqImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDaoJooqImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDefinitionRepositoryJooqImpl;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@Import({
        InMemoryNpcDefinitionSource.class,
        NpcCatalogQueryService.class,
        QuestsDefinitionRepositoryJooqImpl.class,
        PlayerRepositoryJooqImpl.class,
        CampaignDaoJooqImpl.class,
        QuestStatusDaoJooqImpl.class,
        QuestProgressDaoJooqImpl.class,
        SkillsDaoJooqImpl.class,
        WorldRepositoryJooqImpl.class,
        ExplorationDaoJooqImpl.class,
        EncounterDaoJooqImpl.class,
        EncounterDefinitionRepositoryJooqImpl.class
})
public class DatabaseIntegrationTestConfig {

    @Bean
    public DataSource dataSource() {
        SingleConnectionDataSource dataSource = new SingleConnectionDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite::memory:?foreign_keys=on");
        dataSource.setSuppressClose(true);
        return dataSource;
    }

    @Bean
    public Flyway flyway(DataSource dataSource) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
        return flyway;
    }

    @Bean
    public DSLContext dslContext(DataSource dataSource, Flyway flyway) {
        return DSL.using(dataSource, SQLDialect.SQLITE);
    }
}
