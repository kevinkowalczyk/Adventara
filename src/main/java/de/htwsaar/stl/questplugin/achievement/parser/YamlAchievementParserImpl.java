package de.htwsaar.stl.questplugin.achievement.parser;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementConfig;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Collections;
import java.util.Map;


@Component
public class YamlAchievementParserImpl implements AchievementParser {

    @Override
    public Map<AchievementType, Achievement> parse(InputStream inputStream) {

        Yaml yaml = new Yaml();

        //snake YAML liest die YAML Daten aus dem inputStream
        // und baut daraus ein JavaObjekt vom Typ AchievementConfig
        // Dabei wird die Map<AchievementType, Achievement> mit den YAML Daten gefüllt
        AchievementConfig config = yaml.loadAs(inputStream, AchievementConfig.class);

        // wenn das Config Objekt null ist oder die Achievement Map null ist,
        // dann gib eine leere Map zurück
        if (config == null || config.getAchievements() == null) {
            return Collections.emptyMap();
        }

        return config.getAchievements();

    }
}
