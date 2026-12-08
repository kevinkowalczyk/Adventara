package io.github.kevinkowalczyk.testconfig;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardItemCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.definition.registry.QuestRegistry;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader.QuestLoader;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.QuestMapper;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry.QuestRegistryImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.cyclic.CyclicDependencyValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;

/**
 * Supplies the shared village-story quest fixtures for tests that need real
 * YAML loading. The package deliberately lies outside TestConfig's component
 * scan, so this primary registry is active only when a test imports it.
 */
@Configuration(proxyBeanMethods = false)
public class DaoIntegrationQuestTestConfig {

    public static final QuestId GATHER_TIMBER_QUEST_ID = QuestId.of("gather_timber_for_the_watch");
    public static final QuestId DEFEND_WATCH_QUEST_ID = QuestId.of("defend_the_village_watch");
    public static final QuestId RETIRED_ERRAND_QUEST_ID = QuestId.of("retired_millers_errand");
    public static final QuestId DISCOVER_ANCIENT_CITY_QUEST_ID = QuestId.of("discover_ancient_echoes");
    public static final QuestId DELIVER_BARRICADE_SUPPLIES_QUEST_ID = QuestId.of("deliver_barricade_supplies");

    private static final List<String> FIXTURE_RESOURCE_NAMES = List.of(
            "dao-integration/gather_timber_for_the_watch.yml",
            "dao-integration/defend_the_village_watch.yml",
            "dao-integration/retired_millers_errand.yml",
            "dao-integration/discover_ancient_echoes.yml",
            "dao-integration/deliver_barricade_supplies.yml"
    );

    @Bean
    @Primary
    QuestRegistry daoIntegrationQuestRegistry(
            NpcCatalogQuery npcRepository,
            QuestLoader questLoader,
            QuestValidator questValidator,
            CyclicDependencyValidator cyclicDependencyValidator,
            QuestMapper questMapper,
            RewardItemCatalogQuery rewardItems
    ) {
        return new QuestRegistryImpl(
                npcRepository,
                questLoader,
                questValidator,
                FIXTURE_RESOURCE_NAMES,
                cyclicDependencyValidator,
                questMapper,
                rewardItems
        );
    }
}
