package de.htwsaar.stl.questplugin.quest.model;

import de.htwsaar.stl.questplugin.GuiTextFormat;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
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