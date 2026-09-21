package de.htwsaar.stl.questplugin.testsupport;

import de.htwsaar.stl.questplugin.campaign.infrastructure.database.CampaignDaoJooqImpl;
import de.htwsaar.stl.questplugin.exploration.infrastructure.database.ExplorationDaoJooqImpl;
import de.htwsaar.stl.questplugin.minecraft.tracker.block.database.WorldRepositoryJooqImpl;
import de.htwsaar.stl.questplugin.npc.YamlNpcRepositoryImpl;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerRepositoryJooqImpl;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDaoJooqImpl;
import de.htwsaar.stl.questplugin.quest.database.QuestsDefinitionRepositoryJooqImpl;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.SkillsDaoJooqImpl;
import de.htwsaar.stl.questplugin.status.database.QuestStatusDaoJooqImpl;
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
        YamlNpcRepositoryImpl.class,
        QuestsDefinitionRepositoryJooqImpl.class,
        PlayerRepositoryJooqImpl.class,
        CampaignDaoJooqImpl.class,
        QuestStatusDaoJooqImpl.class,
        QuestProgressDaoJooqImpl.class,
        SkillsDaoJooqImpl.class,
        WorldRepositoryJooqImpl.class,
        ExplorationDaoJooqImpl.class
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
