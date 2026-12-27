package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionFile;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AreaLoaderYamlImpl implements AreaLoader {

    private final AreaParser parser;
    private final AreaFile areaFile;

    @Override
    public AreaFileConfig load() throws IOException {
        return new YamlDefinitionFile(areaFile.path(), "area")
                .load(parser::parse, config -> config.getAreas() == null || config.getAreas().isEmpty())
                .orElseGet(AreaFileConfig::new);
    }
}
