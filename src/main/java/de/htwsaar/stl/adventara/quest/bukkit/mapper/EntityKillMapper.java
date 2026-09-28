package de.htwsaar.stl.adventara.quest.bukkit.mapper;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.progress.mapping.EntityKillMapping;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import org.bukkit.entity.EntityType;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
public class EntityKillMapper {

    private final Map<EntityType, EntityKillMapping> template = new EnumMap<>(EntityType.class);

    public EntityKillMapper() {

        // ---- Hostile: Normal Mobs ----
        template.put(EntityType.ZOMBIE,               mapping(SkillType.COMBAT, QuestTargetType.GOBLIN, 2));
        template.put(EntityType.ZOMBIFIED_PIGLIN,     mapping(SkillType.COMBAT, QuestTargetType.ORC, 3));
        template.put(EntityType.PIGLIN,               mapping(SkillType.COMBAT, QuestTargetType.ORC_RAIDER, 4));
        template.put(EntityType.HUSK,                 mapping(SkillType.COMBAT, QuestTargetType.DESERT_GOBLIN, 3));

        template.put(EntityType.SKELETON,             mapping(SkillType.COMBAT, QuestTargetType.ARCHER, 5));
        template.put(EntityType.STRAY,                mapping(SkillType.COMBAT, QuestTargetType.FROST_ARCHER, 6));
        template.put(EntityType.WITHER_SKELETON,      mapping(SkillType.COMBAT, QuestTargetType.DARK_ARCHER, 12));

        template.put(EntityType.SPIDER,               mapping(SkillType.COMBAT, QuestTargetType.SPIDER, 3));
        template.put(EntityType.CAVE_SPIDER,          mapping(SkillType.COMBAT, QuestTargetType.VENOM_SPIDER, 4));

        template.put(EntityType.CREEPER,              mapping(SkillType.COMBAT, QuestTargetType.ALIEN, 4));
        template.put(EntityType.ENDERMAN,             mapping(SkillType.COMBAT, QuestTargetType.WRAITH, 8));
        template.put(EntityType.ENDERMITE,            mapping(SkillType.COMBAT, QuestTargetType.SWARM_MITE, 1));
        template.put(EntityType.SILVERFISH,           mapping(SkillType.COMBAT, QuestTargetType.SWARM_BUG, 1));

        template.put(EntityType.WITCH,                mapping(SkillType.COMBAT, QuestTargetType.HAG, 6));

        // ---- Hostile: Slimes / Nether ----
        template.put(EntityType.SLIME,                mapping(SkillType.COMBAT, QuestTargetType.OOZE, 2));
        template.put(EntityType.MAGMA_CUBE,           mapping(SkillType.COMBAT, QuestTargetType.EMBER_OOZE, 3));
        template.put(EntityType.BLAZE,                mapping(SkillType.COMBAT, QuestTargetType.FLAME_SPIRIT, 10));
        template.put(EntityType.GHAST,                mapping(SkillType.COMBAT, QuestTargetType.SPECTER, 15));
        template.put(EntityType.HOGLIN,               mapping(SkillType.COMBAT, QuestTargetType.BOAR_BEAST, 5));

        // ---- Hostile: Water / Sky ----
        template.put(EntityType.DROWNED,              mapping(SkillType.COMBAT, QuestTargetType.MERFOLK, 4));
        template.put(EntityType.PHANTOM,              mapping(SkillType.COMBAT, QuestTargetType.NIGHT_STALKER, 5));
        template.put(EntityType.GUARDIAN,             mapping(SkillType.COMBAT, QuestTargetType.SEA_SENTINEL, 8));
        template.put(EntityType.ELDER_GUARDIAN,       mapping(SkillType.COMBAT, QuestTargetType.SEA_TITAN, 40));

        // ---- Hostile: Illager / End ----
        template.put(EntityType.SHULKER,              mapping(SkillType.COMBAT, QuestTargetType.VAULT_KEEPER, 10));
        template.put(EntityType.VEX,                  mapping(SkillType.COMBAT, QuestTargetType.SPRITE, 3));
        template.put(EntityType.VINDICATOR,           mapping(SkillType.COMBAT, QuestTargetType.CULTIST, 6));
        template.put(EntityType.EVOKER,               mapping(SkillType.COMBAT, QuestTargetType.WARLOCK, 12));
        template.put(EntityType.PILLAGER,             mapping(SkillType.COMBAT, QuestTargetType.BANDIT, 5));
        template.put(EntityType.RAVAGER,              mapping(SkillType.COMBAT, QuestTargetType.BEAST_OF_WAR, 20));

        // ---- Hostile: Bosses ----
        template.put(EntityType.WARDEN,               mapping(SkillType.COMBAT, QuestTargetType.ANCIENT_HORROR, 100));
        template.put(EntityType.WITHER,               mapping(SkillType.COMBAT, QuestTargetType.DEMON_LORD, 150));
        template.put(EntityType.ENDER_DRAGON,         mapping(SkillType.COMBAT, QuestTargetType.DRAGON, 500));

        // ---- Passive / Neutral: no Combat-Skill, but Quest relevant ----
        template.put(EntityType.COW,                  mapping(null, QuestTargetType.COW, 0));
        template.put(EntityType.PIG,                  mapping(null, QuestTargetType.PIG, 0));
        template.put(EntityType.SHEEP,                mapping(null, QuestTargetType.SHEEP, 0));
        template.put(EntityType.CHICKEN,              mapping(null, QuestTargetType.CHICKEN, 0));
        template.put(EntityType.RABBIT,               mapping(null, QuestTargetType.RABBIT, 0));
        template.put(EntityType.HORSE,                mapping(null, QuestTargetType.HORSE, 0));
        template.put(EntityType.WOLF,                 mapping(null, QuestTargetType.WOLF, 0));
        template.put(EntityType.CAT,                  mapping(null, QuestTargetType.CAT, 0));
        template.put(EntityType.VILLAGER,             mapping(null, QuestTargetType.VILLAGER, 0));
        template.put(EntityType.BEE,                  mapping(null, QuestTargetType.BEE, 0));
        template.put(EntityType.FOX,                  mapping(null, QuestTargetType.FOX, 0));
        template.put(EntityType.PANDA,                mapping(null, QuestTargetType.PANDA, 0));
        template.put(EntityType.TURTLE,               mapping(null, QuestTargetType.TURTLE, 0));
        template.put(EntityType.DOLPHIN,              mapping(null, QuestTargetType.DOLPHIN, 0));
        template.put(EntityType.SQUID,                mapping(null, QuestTargetType.SQUID, 0));
        template.put(EntityType.POLAR_BEAR,           mapping(null, QuestTargetType.POLAR_BEAR, 0));
        template.put(EntityType.LLAMA,                mapping(null, QuestTargetType.LLAMA, 0));
        template.put(EntityType.PARROT,               mapping(null, QuestTargetType.PARROT, 0));
        template.put(EntityType.OCELOT,               mapping(null, QuestTargetType.OCELOT, 0));
        template.put(EntityType.MOOSHROOM,            mapping(null, QuestTargetType.MUSHROOM_COW, 0));
    }

    private EntityKillMapping mapping(SkillType ability, QuestTargetType questTargetType, int xp) {
        Optional<EntityKillMapping.AbilityGain> gain = ability == null
                ? Optional.empty()
                : Optional.of(new EntityKillMapping.AbilityGain(ability, xp));

        return new EntityKillMapping(gain, Optional.ofNullable(questTargetType));
    }

    public Map<EntityType, EntityKillMapping> getAll() {
        return Collections.unmodifiableMap(template);
    }

    public Optional<EntityKillMapping> resolve(EntityType entityType) {

        if (template.containsKey(entityType)) {
            return Optional.ofNullable(template.get(entityType));
        }

        return Optional.empty();
    }
}