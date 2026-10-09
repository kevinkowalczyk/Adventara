package de.htwsaar.stl.adventara.quest.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.QuestArea;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.AreaConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import java.util.Optional;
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
                config.getTarget(), config.getAmount(),
                Optional.ofNullable(config.getArea()).map(this::mapArea));
    }

    private QuestArea mapArea(AreaConfig area) {
        return new QuestArea(area.getWorld(), area.getCenter().getX(), area.getCenter().getZ(),
                area.getRadius(), Optional.ofNullable(area.getDisplayName()));
    }
}
