package de.htwsaar.stl.adventara.dialogue.infrastructure.config;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class QuestStatusDefinitionConfig {

    private String id;
    private QuestStatus status;

}
