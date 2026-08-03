package de.htwsaar.stl.questplugin.rewards;

import de.htwsaar.stl.questplugin.quest.model.Reward;

public interface RewardMapper<T> {

    T map(Reward reward);

}
