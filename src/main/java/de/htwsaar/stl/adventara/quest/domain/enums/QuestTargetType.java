package de.htwsaar.stl.adventara.quest.domain.enums;

import java.util.EnumSet;
import java.util.Set;

public enum QuestTargetType {
    // ==================== Hostile Mobs ====================
    GOBLIN,          // Zombie
    ORC,             // Zombified Piglin
    ORC_RAIDER,      // Piglin
    DESERT_GOBLIN,   // Husk
    ARCHER,          // Skeleton
    FROST_ARCHER,    // Stray
    DARK_ARCHER,     // Wither Skeleton
    SPIDER,          // Spider
    VENOM_SPIDER,    // Cave Spider
    ALIEN,           // Creeper
    WRAITH,          // Enderman
    SWARM_MITE,      // Endermite
    HAG,             // Witch
    OOZE,            // Slime
    EMBER_OOZE,      // Magma Cube
    FLAME_SPIRIT,    // Blaze
    SPECTER,         // Ghast
    BOAR_BEAST,      // Hoglin
    MERFOLK,         // Drowned
    NIGHT_STALKER,   // Phantom
    SEA_SENTINEL,    // Guardian
    SEA_TITAN,       // Elder Guardian
    VAULT_KEEPER,    // Shulker
    SPRITE,          // Vex
    CULTIST,         // Vindicator
    WARLOCK,         // Evoker
    BANDIT,          // Pillager
    BEAST_OF_WAR,    // Ravager
    SWARM_BUG,       // Silverfish
    ANCIENT_HORROR,  // Warden
    DEMON_LORD,      // Wither
    DRAGON,          // Ender Dragon

    // ==================== Passive / Neutral Mobs ====================
    COW,
    PIG,
    SHEEP,
    CHICKEN,
    RABBIT,
    HORSE,
    WOLF,
    CAT,
    VILLAGER,
    BEE,
    FOX,
    PANDA,
    TURTLE,
    DOLPHIN,
    SQUID,
    POLAR_BEAR,
    LLAMA,
    PARROT,
    OCELOT,
    MUSHROOM_COW,

    // ==================== Blocks / Resources ====================
    WOOD,
    STONE,
    COAL,
    IRON,
    GOLD,
    DIAMOND,
    EMERALD,
    REDSTONE,
    LAPIS,
    NETHERITE,
    SAND,
    DIRT,
    GRAVEL,
    CLAY,
    ICE,
    OBSIDIAN,
    LEAVES,
    WOOL,

    // ==================== Plants / Harvest ====================
    WHEAT,
    CARROT,
    POTATO,
    BEETROOT,
    PUMPKIN,
    MELON,
    SUGAR_CANE,
    CACTUS,
    MUSHROOM,
    NETHER_WART,

    // ==================== Exploration ====================
    ANCIENT_CITY,
    VILLAGE;

    private static final Set<QuestTargetType> ENTITY_TARGETS =
            Set.copyOf(EnumSet.range(GOBLIN, MUSHROOM_COW));

    public boolean isEntityTarget() {
        return ENTITY_TARGETS.contains(this);
    }
}
