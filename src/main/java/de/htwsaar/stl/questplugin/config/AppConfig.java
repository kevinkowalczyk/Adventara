package de.htwsaar.stl.questplugin.config;

import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.io.File;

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
    }
}