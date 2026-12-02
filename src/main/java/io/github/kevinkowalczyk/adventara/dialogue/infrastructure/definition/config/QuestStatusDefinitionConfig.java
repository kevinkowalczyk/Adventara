package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** A quest condition with either one {@code status} or a list of accepted {@code statuses}. */
@Getter @Setter
public class QuestStatusDefinitionConfig {

    private String id;
    private String status;
    private List<String> statuses;

    /** @return the accepted status names, whichever of the two fields is set */
    public List<String> acceptedStatuses() {
        if (statuses != null) {
            return statuses;
        }
        return status == null ? List.of() : List.of(status);
    }

}
