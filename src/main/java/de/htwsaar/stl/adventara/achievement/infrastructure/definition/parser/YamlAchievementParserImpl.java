package de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementConfig;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

import java.io.InputStream;
import java.util.Collections;
import java.util.Map;

@Component
public class YamlAchievementParserImpl implements AchievementParser {

    private final Yaml yaml = new Yaml(
            new Constructor(AchievementConfig.class, new LoaderOptions())
    );

    @Override
    public Map<AchievementType, Achievement> parse(InputStream inputStream) {

        AchievementConfig config = yaml.loadAs(inputStream, AchievementConfig.class);

        if (config == null || config.getAchievements() == null) {
            return Collections.emptyMap();
        }

        return config.getAchievements();

    }
}