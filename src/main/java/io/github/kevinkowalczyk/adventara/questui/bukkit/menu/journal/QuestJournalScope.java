package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.journal;

/** Which quests the journal lists, cycled with the scope button. */
public enum QuestJournalScope {
    /** Every quest of every in-progress campaign plus side quests. */
    EVERYTHING("Everything"),
    /** Quests of the tracked campaign. */
    STORY("Story"),
    /** Quests of all in-progress campaigns. */
    ALL_CAMPAIGNS("All campaigns"),
    /** Quests outside of campaigns. */
    SIDE_QUESTS("Side quests");

    private final String label;

    QuestJournalScope(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public QuestJournalScope next() {
        QuestJournalScope[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public QuestJournalScope previous() {
        QuestJournalScope[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }
}
