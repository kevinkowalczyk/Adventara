package de.htwsaar.stl.adventara.quest.domain.rewards;

import de.htwsaar.stl.adventara.quest.domain.model.Reward;

import java.util.Optional;

public interface RewardMapper<T> {

    Optional<T> map(Reward reward);

}
