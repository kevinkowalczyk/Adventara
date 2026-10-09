package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.StructureObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import java.util.Optional;
import org.bukkit.Material;
import org.springframework.stereotype.Component;


/** Selects a stable vanilla icon from a quest's first configured objective. */
@Component
public class QuestIconFactory {

    public Material iconFor(Quest quest) {
        return quest.getObjectives().stream()
                .map(this::objectiveIcon)
                .flatMap(Optional::stream)
                .findFirst()
                .orElseGet(() -> fallbackFor(quest.getQuestType()));
    }

    /** Chooses a usable inventory item while keeping non-item blocks on the category fallback. */
    private Optional<Material> objectiveIcon(Objective objective) {
        if (objective instanceof BlockTagObjective tagged) {
            return Optional.of(tagged.tag().namespacedKey().equals("minecraft:logs")
                    ? Material.OAK_LOG : Material.BOOK);
        }
        if (objective instanceof StructureObjective) {
            return Optional.of(Material.MAP);
        }
        if (objective instanceof BlockObjective block) {
            Material material = Material.matchMaterial(block.target().namespacedKey());
            return material != null && material.isItem() ? Optional.of(material) : Optional.empty();
        }
        if (objective instanceof EntityKillObjective enemy) {
            Material egg = Material.matchMaterial(enemy.target().namespacedKey() + "_spawn_egg");
            return Optional.of(egg != null ? egg : Material.IRON_SWORD);
        }
        return Optional.empty();
    }

    private Material fallbackFor(QuestType questType) {
        if (questType == null) {
            return Material.BOOK;
        }

        return switch (questType) {
            case FARMING -> Material.WHEAT;
            case FIGHTING -> Material.IRON_SWORD;
            case EXPLORATION -> Material.COMPASS;
        };
    }
}
