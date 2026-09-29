package de.htwsaar.stl.adventara.quest.domain.model.objective;

/** Common data of a validated quest objective. Type-specific data lives in its implementation. */
public sealed interface Objective permits ProgressObjective, DeliveryObjective {

    String getKey();

    String getTitle();

    int getAmount();

}
