package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.WorldRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.database.ExplorationDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.npc.application.service.NpcCatalogQueryService;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.InMemoryNpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestsDefinitionRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepositoryJooqImpl;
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
