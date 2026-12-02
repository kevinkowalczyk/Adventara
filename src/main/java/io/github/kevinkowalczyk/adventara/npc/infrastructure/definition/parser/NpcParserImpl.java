package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import java.io.InputStream;
import java.util.List;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

@Component
public class NpcParserImpl implements NpcParser {
    private final Yaml yaml = new Yaml(new Constructor(NpcFileConfig.class, new LoaderOptions()));

    @Override
    public NpcFileConfig parse(InputStream is) {
        if (is == null) {
            NpcFileConfig empty = new NpcFileConfig();
            empty.setNpcs(List.of());
            return empty;
        }
        NpcFileConfig config = yaml.load(is);
        return config == null ? new NpcFileConfig() : config;
    }
}
