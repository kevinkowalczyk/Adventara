package de.htwsaar.stl.adventara.quest.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import org.springframework.stereotype.Component;

/** Creates one validated domain objective from a YAML objective configuration. */
@Component
public class ObjectiveFactory {

    public Objective create(ObjectiveConfig config) {
        return switch (config.getType()) {
            case null -> progress(config);
            case PROGRESS -> progress(config);
            case DELIVERY -> new DeliveryObjective(config.getKey(), config.getTitle(),
                    config.getNpc(), config.getItem(), config.getAmount());
        };
    }

    private ProgressObjective progress(ObjectiveConfig config) {
        return new ProgressObjective(config.getKey(), config.getTitle(),
                config.getTarget(), config.getAmount());
    }
}
