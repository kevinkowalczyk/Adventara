package de.htwsaar.stl.questplugin.skills.abilities;

import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class AbilityRegistry {

    private final Map<SkillType, Map<AbilityType, NavigableMap<Integer, AbilityValue>>> skillsByType = new EnumMap<>(SkillType.class);

    public AbilityRegistry() {
        skillsByType.put(
                SkillType.MINING,
                Map.of(AbilityType.DOUBLE_DROP_CHANCE,
                        new TreeMap<>(Map.of(
                                5, new AbilityValue(0.05),
                                10, new AbilityValue(0.15),
                                25, new AbilityValue(0.3),
                                50, new AbilityValue(0.5),
                                100, new AbilityValue(0.7)
                        )),

                        AbilityType.XP_MULTIPLIER,
                        new TreeMap<>(Map.of(
                                5, new AbilityValue(1.1),
                                10, new AbilityValue(1.2)
                        ))
                )
        );

        skillsByType.put(
                SkillType.WOODCUTTING,
                Map.of(
                        AbilityType.DOUBLE_DROP_CHANCE,
                        new TreeMap<>(Map.of(
                                5, new AbilityValue(0.05),
                                10, new AbilityValue(0.15)
                        )),

                        AbilityType.XP_MULTIPLIER,
                        new TreeMap<>(Map.of(
                                5, new AbilityValue(1.1),
                                10, new AbilityValue(1.2)
                        )),
                        AbilityType.TREE_FELLER,
                        new TreeMap<>(Map.of(
                                25, new AbilityValue(0.25),
                                50, new AbilityValue(0.50),
                                75, new AbilityValue(0.7),
                                100, new AbilityValue(1.0)
                        ))
                )
        );

        skillsByType.put(
                SkillType.COMBAT,
                Map.of(
                        AbilityType.MAX_HEALTH,
                        new TreeMap<>(Map.of(
                                5, new AbilityValue(1.1),
                                10, new AbilityValue(1.2)
                        )),

                        AbilityType.ATTACK_DAMAGE,
                        new TreeMap<>(Map.of(
                                5, new AbilityValue(1.1),
                                10, new AbilityValue(1.2),
                                15, new AbilityValue(1.3)
                        ))
                )
        );
    }

    public Set<AbilityType> abilityTypesFor(SkillType skillType) {
        return skillsByType.getOrDefault(skillType, Map.of()).keySet();
    }

    public Optional<AbilityValue> highestApplicableAbility(SkillType skillType, AbilityType abilityType, int playerLevel) {
        NavigableMap<Integer, AbilityValue> levelMap = skillsByType.get(skillType).get(abilityType);

        if (levelMap == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                levelMap.floorEntry(playerLevel))
                .map(Map.Entry::getValue);
    }
}