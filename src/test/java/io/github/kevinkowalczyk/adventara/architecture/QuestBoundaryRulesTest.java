package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.UUID;

/** Guards the layers inside the quest feature; {@link FeatureBoundaryRulesTest} guards its public surface. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class QuestBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String QUEST = BASE + ".quest";

    /**
     * Only {@code QuestLog} creates the status, readiness and progress events, so every change goes
     * through the aggregate's rules. Production classes are analysed; tests may build events freely.
     */
    private static final String QUEST_LOG = QUEST + ".domain.log.QuestLog";

    @ArchTest
    static final ArchRule onlyQuestLogCreatesStatusUpdatedEvents = onlyQuestLogCreates(
            QuestStatusUpdatedEvent.class, UUID.class, QuestId.class, QuestStatus.class);

    @ArchTest
    static final ArchRule onlyQuestLogCreatesUnlockedEvents = onlyQuestLogCreates(
            QuestUnlockedEvent.class, UUID.class, QuestId.class);

    @ArchTest
    static final ArchRule onlyQuestLogCreatesActivatedEvents = onlyQuestLogCreates(
            QuestActivatedEvent.class, UUID.class, QuestId.class);

    @ArchTest
    static final ArchRule onlyQuestLogCreatesCompletedEvents = onlyQuestLogCreates(
            QuestCompletedEvent.class, UUID.class, QuestId.class);

    @ArchTest
    static final ArchRule onlyQuestLogCreatesReadyEvents = onlyQuestLogCreates(
            QuestReadyEvent.class, UUID.class, QuestId.class);

    @ArchTest
    static final ArchRule onlyQuestLogCreatesProgressUpdatedEvents = onlyQuestLogCreates(
            ProgressUpdatedEvent.class, UUID.class, QuestId.class);

    @ArchTest
    static final ArchRule onlyQuestLogCreatesMilestoneEvents = onlyQuestLogCreates(
            ObjectiveProgressMilestoneEvent.class, UUID.class, QuestId.class, ObjectiveKey.class,
            int.class, int.class, QuestProgressMileStone.class);

    private static ArchRule onlyQuestLogCreates(Class<?> event, Class<?>... constructorParameters) {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(QUEST_LOG)
                .should().callConstructor(event, constructorParameters)
                .because("quest status events are recorded by QuestLog, so transitions stay guarded");
    }

    @ArchTest
    static final ArchRule questMenusShouldOnlyUseInboundPorts = noClasses()
            .that().resideInAPackage(QUEST + ".bukkit..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    QUEST + ".infrastructure..", QUEST + ".application.service..")
            .because("quest menus, tracker and commands read and act through inbound ports");
}
