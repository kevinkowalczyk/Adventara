package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import org.bukkit.Material;
import org.springframework.stereotype.Component;


/** Selects a stable vanilla icon from a quest's first configured objective. */
@Component
public class QuestIconFactory {

    public Material iconFor(Quest quest) {
        return quest.getObjectives().stream()
                .filter(ProgressObjective.class::isInstance)
                .map(ProgressObjective.class::cast)
                .map(ProgressObjective::target)
                .findFirst()
                .map(this::iconFor)
                .orElseGet(() -> fallbackFor(quest.getQuestType()));
    }

    private Material iconFor(QuestTargetType target) {
        return switch (target) {
            case GOBLIN -> Material.ZOMBIE_HEAD;
            case ORC -> Material.GOLDEN_SWORD;
            case ORC_RAIDER, BANDIT -> Material.CROSSBOW;
            case DESERT_GOBLIN -> Material.SANDSTONE;
            case ARCHER -> Material.BOW;
            case FROST_ARCHER -> Material.TIPPED_ARROW;
            case DARK_ARCHER -> Material.STONE_SWORD;
            case SPIDER -> Material.SPIDER_EYE;
            case VENOM_SPIDER -> Material.FERMENTED_SPIDER_EYE;
            case ALIEN -> Material.GUNPOWDER;
            case WRAITH, SWARM_MITE -> Material.ENDER_PEARL;
            case HAG -> Material.POTION;
            case OOZE -> Material.SLIME_BALL;
            case EMBER_OOZE -> Material.MAGMA_CREAM;
            case FLAME_SPIRIT -> Material.BLAZE_POWDER;
            case SPECTER -> Material.GHAST_TEAR;
            case BOAR_BEAST -> Material.COOKED_PORKCHOP;
            case MERFOLK -> Material.TRIDENT;
            case NIGHT_STALKER -> Material.PHANTOM_MEMBRANE;
            case SEA_SENTINEL -> Material.PRISMARINE_SHARD;
            case SEA_TITAN -> Material.SPONGE;
            case VAULT_KEEPER -> Material.SHULKER_SHELL;
            case SPRITE -> Material.IRON_SWORD;
            case CULTIST -> Material.IRON_AXE;
            case WARLOCK -> Material.TOTEM_OF_UNDYING;
            case BEAST_OF_WAR -> Material.SADDLE;
            case SWARM_BUG -> Material.INFESTED_STONE;
            case ANCIENT_HORROR -> Material.SCULK_SHRIEKER;
            case DEMON_LORD -> Material.NETHER_STAR;
            case DRAGON -> Material.DRAGON_HEAD;

            case COW -> Material.LEATHER;
            case PIG -> Material.PORKCHOP;
            case SHEEP -> Material.WHITE_WOOL;
            case CHICKEN -> Material.FEATHER;
            case RABBIT -> Material.RABBIT_HIDE;
            case HORSE -> Material.SADDLE;
            case WOLF -> Material.BONE;
            case CAT, OCELOT, POLAR_BEAR -> Material.COD;
            case VILLAGER -> Material.EMERALD;
            case BEE -> Material.HONEYCOMB;
            case FOX -> Material.SWEET_BERRIES;
            case PANDA -> Material.BAMBOO;
            case TURTLE -> Material.TURTLE_SCUTE;
            case DOLPHIN -> Material.HEART_OF_THE_SEA;
            case SQUID -> Material.INK_SAC;
            case LLAMA -> Material.LEAD;
            case PARROT -> Material.COOKIE;
            case MUSHROOM_COW -> Material.RED_MUSHROOM;

            case WOOD -> Material.OAK_LOG;
            case STONE -> Material.STONE;
            case COAL -> Material.COAL;
            case IRON -> Material.RAW_IRON;
            case GOLD -> Material.RAW_GOLD;
            case DIAMOND -> Material.DIAMOND;
            case EMERALD -> Material.EMERALD;
            case REDSTONE -> Material.REDSTONE;
            case LAPIS -> Material.LAPIS_LAZULI;
            case NETHERITE -> Material.ANCIENT_DEBRIS;
            case SAND -> Material.SAND;
            case DIRT -> Material.DIRT;
            case GRAVEL -> Material.GRAVEL;
            case CLAY -> Material.CLAY_BALL;
            case ICE -> Material.ICE;
            case OBSIDIAN -> Material.OBSIDIAN;
            case LEAVES -> Material.OAK_LEAVES;
            case WOOL -> Material.WHITE_WOOL;

            case WHEAT -> Material.WHEAT;
            case CARROT -> Material.CARROT;
            case POTATO -> Material.POTATO;
            case BEETROOT -> Material.BEETROOT;
            case PUMPKIN -> Material.PUMPKIN;
            case MELON -> Material.MELON_SLICE;
            case SUGAR_CANE -> Material.SUGAR_CANE;
            case CACTUS -> Material.CACTUS;
            case MUSHROOM -> Material.BROWN_MUSHROOM;
            case NETHER_WART -> Material.NETHER_WART;
            case ANCIENT_CITY, VILLAGE -> Material.MAP;
        };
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
