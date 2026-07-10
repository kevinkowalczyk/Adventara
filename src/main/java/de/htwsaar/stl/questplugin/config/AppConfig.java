package de.htwsaar.stl.questplugin.config;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.quests.service.QuestService;
import de.htwsaar.stl.questplugin.quests.service.QuestStatusService;
import de.htwsaar.stl.questplugin.quests.service.ServiceHolder;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class AppConfig {



    @Configuration
    public class DatabaseConfig {

        private final String path = new File("quest.sqlite").getAbsolutePath();


        @Bean
        public DataSource dataSource() {
            SQLiteDataSource ds = new SQLiteDataSource();
            ds.setUrl("jdbc:sqlite:" + path);
            return ds;
        }

        @Bean
        public Flyway flyway(DataSource dataSource) {
            return Flyway.configure()
                    .dataSource(dataSource)
                    .load();
        }

        @Bean
        public DSLContext dslContext(DataSource dataSource) {
            return DSL.using(dataSource, SQLDialect.SQLITE);
        }

        @Bean
        public Path questPath() throws URISyntaxException {
            URL resourceURL = AppConfig.class.getClassLoader().getResource("quests");
            assert resourceURL != null;
            return Paths.get(resourceURL.toURI());
        }
    }



    @Bean
    public EventBus eventBus() {
        return new EventBus();
    }
}