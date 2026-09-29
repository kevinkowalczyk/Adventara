package de.htwsaar.stl.adventara.quest.domain.model;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class Reward {
    private RewardType name;
    private int amount = 1;

    public String getDisplayName() {
        return GuiTextFormat.formatEnumName(name.name());
    }
}