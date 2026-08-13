package de.htwsaar.stl.questplugin.rewards;

import de.htwsaar.stl.questplugin.quest.model.Reward;

import java.util.Optional;

public interface RewardMapper<T> {

    Optional<T> map(Reward reward);

}
