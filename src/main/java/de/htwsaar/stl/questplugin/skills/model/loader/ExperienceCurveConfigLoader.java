package de.htwsaar.stl.questplugin.skills.model.loader;

import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;

@Component
public class ExperienceCurveConfigLoader {

    private final Yaml yaml = new Yaml();

    public ExperienceCurve load(InputStream is) {
        Map<String, Object> raw = yaml.load(is);

        Map<String, Object> curveConfig = (Map<String, Object>) raw.get("experienceCurve");

        String type = (String) curveConfig.get("type");
        int base = (int) curveConfig.get("base");

        return switch (type) {
            case "LINEAR" -> new LinearExperienceCurve(base, (int) curveConfig.get("increment"));
            case "EXPONENTIAL" -> new ExponentialExperienceCurve(base, (double) curveConfig.get("increment"));
            default -> throw new UnsupportedExperienceCurveException("Type: " + type + " does not exist!");
        };
    }
}