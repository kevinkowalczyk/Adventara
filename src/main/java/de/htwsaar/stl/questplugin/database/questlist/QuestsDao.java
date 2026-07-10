package de.htwsaar.stl.questplugin.database.questlist;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface QuestsDao {

    public Map<String, Quest> getQuests();

    public Optional<Quest> getQuest(String questName);

    public Collection<String> getRequirements(String questName);

    public Collection<Objective> getObjectives(String questName);
}
