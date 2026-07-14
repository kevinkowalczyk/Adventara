package de.htwsaar.stl.questplugin;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.config.AppConfig;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import javax.sql.DataSource;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Logger;
import java.util.stream.Stream;

@Configuration
@ComponentScan(
        basePackages = "de.htwsaar.stl.questplugin",
        excludeFilters = {
                @ComponentScan.Filter(
                        type = FilterType.ASSIGNABLE_TYPE,
                        classes = AppConfig.class
                ),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "de\\.htwsaar\\.stl\\.questplugin\\.minecraft\\..*"
                )
        }

)
public class TestConfig {

    @Bean
    public DataSource dataSource() {
        SingleConnectionDataSource dataSource = new SingleConnectionDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite::memory:");
        dataSource.setSuppressClose(true);
        return dataSource;
    }

    @Bean
    public Logger logger() {
        return Logger.getLogger("QuestPlugin");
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
    public DSLContext dslContext(DataSource dataSource) {
        return DSL.using(dataSource, SQLDialect.SQLITE);
    }

    @Bean
    public List<String> questResourceNames() throws IOException, URISyntaxException {
        List<String> names = new ArrayList<>();
        URL dirUrl = AppConfig.class.getClassLoader().getResource("quests");

        if (dirUrl == null) {
            return names;
        }

        Path dir = Paths.get(dirUrl.toURI());
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(p -> !Files.isDirectory(p))
                    .map(p -> "quests/" + p.getFileName().toString())
                    .filter(n -> n.endsWith(".yml") || n.endsWith(".yaml"))
                    .forEach(names::add);
        }
        return names;
    }

    @Bean
    public EventBus eventBus() {
        return new EventBus();
    }
}