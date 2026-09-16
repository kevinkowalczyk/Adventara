package de.htwsaar.stl.questplugin.quest.model;

import de.htwsaar.stl.questplugin.GuiTextFormat;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class Requirement {

    private RequirementType type;

    private SkillType skill;
    private String quest;
    private int level;
    private String npc;

    public boolean isMet(RequirementContext context) {
        return switch (type) {
            case QUEST -> context.completedQuests().contains(quest);
            case SKILL -> context.skills()
                    .stream()
                    .anyMatch(skill ->
                            skill.getSkillType() == this.skill
                                    && skill.getAbilityLevel() >= level);
            case TALK_TO_NPC -> context.activatedViaNpc()
                    .filter(npc::equals)
                    .isPresent();
        };
    }

    public String getDisplayName() {
        return switch (type) {
            case QUEST -> "Quest: " + quest;
            case SKILL -> GuiTextFormat.formatEnumName(skill.name()) + " Level: " + level;
            case TALK_TO_NPC -> npc;
        };
    }
}