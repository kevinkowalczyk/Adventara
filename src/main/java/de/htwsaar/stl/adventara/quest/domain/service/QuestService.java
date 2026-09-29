package de.htwsaar.stl.adventara.quest.domain.service;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface QuestService {

    Map<String, Quest> getAllQuests();

    /** Get all Quests
     *
     * @return all Quests with their name as the key.
     */
    Map<String, Quest> getPlayableQuests();

    /** Returns Quest with given key
     *
     * @param key key of the Quest
     * @return found Quest
     */
    Quest getQuest(String key);

    Map<String, Quest> getDeprecatedQuests();

    /** Get requirements of a Quest by its key
     *
     * @param key key of the Quest
     * @return Collection of Requirements
     */
    Collection<Requirement> getRequirements(String key);

    List<Quest> getEligibleOffers(String npcId);

    List<Quest> getDeliveryQuests(String npcId);

}
