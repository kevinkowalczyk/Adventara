package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

/** Checks configured {@code CRAFT_ITEM} objectives against the server's loaded crafting recipes. */
public interface CraftableObjectivesCheck {

    /** Logs a single warning listing every {@code CRAFT_ITEM} objective whose item has no crafting recipe. */
    void warnAboutUncraftableItems();
}
