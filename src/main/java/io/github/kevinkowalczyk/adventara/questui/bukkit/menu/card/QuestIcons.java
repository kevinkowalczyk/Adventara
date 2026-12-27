package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;

/** Chooses a quest card's icon from its first objective, falling back to its type. */
final class QuestIcons {

    private QuestIcons() {
    }

    /** @return the icon key of the first objective, or the type fallback for quests without one */
    static String iconKey(Quest quest) {
        if (quest.objectives().isEmpty()) {
            return fallbackKey(quest.questType());
        }
        return switch (quest.objectives().getFirst()) {
            case BlockTagObjective tagged -> QuestDetailModel.tagIcon(tagged.tag().namespacedKey());
            case StructureObjective ignored -> QuestDetailModel.STRUCTURE_ICON;
            case BlockObjective block -> block.target().namespacedKey();
            case EntityKillObjective kill -> kill.target().namespacedKey() + "_spawn_egg";
            case DeliveryObjective delivery -> "minecraft:" + delivery.item();
            case EncounterObjective ignored -> QuestDetailModel.ENCOUNTER_ICON;
            case VisitLocationObjective ignored -> QuestDetailModel.VISIT_ICON;
            case TalkToNpcObjective ignored -> QuestDetailModel.TALK_ICON;
            case CraftItemObjective craft -> craft.item().namespacedKey();
        };
    }

    static String fallbackKey(QuestType type) {
        if (type == null) {
            return "minecraft:book";
        }
        return switch (type) {
            case FARMING -> "minecraft:wheat";
            case FIGHTING -> "minecraft:iron_sword";
            case EXPLORATION -> "minecraft:compass";
        };
    }
}
