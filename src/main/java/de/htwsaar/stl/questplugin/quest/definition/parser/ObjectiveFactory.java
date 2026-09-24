package de.htwsaar.stl.questplugin.quest.definition.parser;

import de.htwsaar.stl.questplugin.quest.definition.config.ObjectiveConfig;
import de.htwsaar.stl.questplugin.quest.model.objective.DeliveryObjective;
import de.htwsaar.stl.questplugin.quest.model.objective.Objective;
import de.htwsaar.stl.questplugin.quest.model.objective.ProgressObjective;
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
