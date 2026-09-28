package de.htwsaar.stl.adventara.quest.domain.model;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class Quest {

    private String id;
    private String name;
    private String description;
    private Availability method;
    private QuestType questType;
    private boolean deprecated;

    private List<Objective> objectives = List.of();
    private List<Reward> rewards = List.of();
    private List<Requirement> requirements = List.of();

}
