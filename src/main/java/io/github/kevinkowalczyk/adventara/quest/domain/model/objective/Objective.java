package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

/** Common data of a validated quest objective. Type-specific data lives in its implementation. */
public sealed interface Objective permits DeliveryObjective, TalkToNpcObjective, StructureObjective,
        VisitLocationObjective, BlockTagObjective, BlockObjective, EntityKillObjective,
        EncounterObjective, CraftItemObjective {

    ObjectiveKey getKey();

    String getTitle();

    int getAmount();

}
