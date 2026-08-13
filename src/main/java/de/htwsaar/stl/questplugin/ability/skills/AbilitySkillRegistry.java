package de.htwsaar.stl.questplugin.ability.skills;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillValue;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillType;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class AbilitySkillRegistry {

    private final Map<AbilityType, Map<SkillType, NavigableMap<Integer, SkillValue>>> skillsByType = new EnumMap<>(AbilityType.class);

    public AbilitySkillRegistry() {
        skillsByType.put(
                AbilityType.MINING,
                Map.of(SkillType.DOUBLE_DROP_CHANCE,
                        new TreeMap<>(Map.of(
                                5, new SkillValue(0.05),
                                10, new SkillValue(0.15),
                                25, new SkillValue(0.3),
                                50, new SkillValue(0.5),
                                100, new SkillValue(0.7)
                        )),

                        SkillType.XP_MULTIPLIER,
                        new TreeMap<>(Map.of(
                                5, new SkillValue(1.1),
                                10, new SkillValue(1.2)
                        ))
                )
        );

        skillsByType.put(
                AbilityType.WOODCUTTING,
                Map.of(
                        SkillType.DOUBLE_DROP_CHANCE,
                        new TreeMap<>(Map.of(
                                5, new SkillValue(0.05),
                                10, new SkillValue(0.15)
                        )),

                        SkillType.XP_MULTIPLIER,
                        new TreeMap<>(Map.of(
                                5, new SkillValue(1.1),
                                10, new SkillValue(1.2)
                        )),
                        SkillType.TREE_FELLER,
                        new TreeMap<>(Map.of(
                                25, new SkillValue(0.25),
                                50, new SkillValue(0.50),
                                75, new SkillValue(0.7),
                                100, new SkillValue(1.0)
                        ))
                )
        );

        skillsByType.put(
                AbilityType.COMBAT,
                Map.of(
                        SkillType.MAX_HEALTH,
                        new TreeMap<>(Map.of(
                                5, new SkillValue(1.1),
                                10, new SkillValue(1.2)
                        )),

                        SkillType.ATTACK_DAMAGE,
                        new TreeMap<>(Map.of(
                                5, new SkillValue(1.1),
                                10, new SkillValue(1.2),
                                15, new SkillValue(1.3)
                        ))
                )
        );
    }

    public Set<SkillType> skillTypesFor(AbilityType abilityType) {
        return skillsByType.getOrDefault(abilityType, Map.of()).keySet();
    }

    public Optional<SkillValue> highestApplicableSkill(AbilityType abilityType, SkillType skillType, int playerLevel) {
        NavigableMap<Integer, SkillValue> levelMap = skillsByType.get(abilityType).get(skillType);

        if (levelMap == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                levelMap.floorEntry(playerLevel))
                .map(Map.Entry::getValue);
    }
}