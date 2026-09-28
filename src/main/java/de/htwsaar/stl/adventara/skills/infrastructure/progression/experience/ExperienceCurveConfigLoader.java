package de.htwsaar.stl.adventara.skills.infrastructure.progression.experience;

import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExperienceCurve;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExponentialExperienceCurve;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.LinearExperienceCurve;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.UnsupportedExperienceCurveException;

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

        if (base <= 0) {
            throw new IllegalArgumentException("Base cannot be below 0: " + base);
        }

        double value = ((Number) curveConfig.get("increment")).doubleValue();

        if (value < 0.0) {
            throw new IllegalArgumentException("Value cannot be below 0.0: " + value);
        }

        return switch (type) {
            case "LINEAR" -> new LinearExperienceCurve(base, (int) value);
            case "EXPONENTIAL" -> new ExponentialExperienceCurve(base, value);
            default -> throw new UnsupportedExperienceCurveException("Type: " + type + " does not exist!");
        };
    }
}
