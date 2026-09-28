package de.htwsaar.stl.adventara.npc.infrastructure.parser;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;

@Component
public class NpcParserImpl implements NpcParser {

    private final Yaml yaml = new Yaml(
            new Constructor(NpcConfig.class, new LoaderOptions())
    );

    @Override
    public List<NpcDefinition> parse(InputStream is) {

        if (is == null) {
            return Collections.emptyList();
        }

        NpcConfig config = yaml.load(is);

        return config.getNpcs();
    }
}