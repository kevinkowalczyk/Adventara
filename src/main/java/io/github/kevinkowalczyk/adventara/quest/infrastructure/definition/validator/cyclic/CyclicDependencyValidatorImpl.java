package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.cyclic;

import com.google.common.graph.GraphBuilder;
import com.google.common.graph.Graphs;
import com.google.common.graph.MutableGraph;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Primary
@Component
@RequiredArgsConstructor
public class CyclicDependencyValidatorImpl implements CyclicDependencyValidator {

    @Override
    public boolean validateNoCyclicDependencies(List<QuestConfig> quests) {
        MutableGraph<String> graph = createGraph(quests);
        return !(Graphs.hasCycle(graph));
    }

    private MutableGraph<String> createGraph(List<QuestConfig> quests) {
        MutableGraph<String> graph = GraphBuilder.directed().allowsSelfLoops(true).build();
        for (QuestConfig quest : quests) {
            graph.addNode(quest.getId());
        }
        for (QuestConfig quest : quests) {
            for (RequirementConfig requirement : Optional.ofNullable(quest.getRequirements()).orElse(List.of())) {
                if (requirement.getType() == RequirementType.QUEST) {
                    graph.putEdge(quest.getId(), requirement.getQuest());
                }
            }
        }
        return graph;
    }
}
