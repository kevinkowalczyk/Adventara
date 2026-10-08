package de.htwsaar.stl.adventara.notification.bukkit.factory;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterOutcome;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.notification.bukkit.Notification;
import de.htwsaar.stl.adventara.notification.bukkit.NotificationPriority;
import de.htwsaar.stl.adventara.notification.bukkit.chat.AbilityChatNotification;
import de.htwsaar.stl.adventara.notification.bukkit.chat.QuestChatNotification;
import de.htwsaar.stl.adventara.notification.bukkit.messages.MessageService;
import de.htwsaar.stl.adventara.notification.bukkit.title.TitleNotification;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Sound;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationFactory {

    private final MessageService messageService;

    public Notification achievementUnlocked(String name, AchievementRank rank) {
        String path = "notifications.achievement-unlocked.";
        TagResolver subject = Placeholder.unparsed("achievement", name);
        TagResolver displayRank = Placeholder.component("rank", messageService.getMessage(
                path + "ranks." + rank.name().toLowerCase(Locale.ROOT)));
        return new TitleNotification(
                messageService.getMessage(path + "title", subject, displayRank),
                messageService.getMessage(path + "subtitle", subject, displayRank),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                NotificationPriority.HIGH);
    }

    /** Creates the configured title for the final result of one encounter attempt. */
    public Notification encounterFinished(String encounterName, EncounterOutcome outcome) {
        String key = switch (outcome) {
            case COMPLETED -> "encounter-completed";
            case FAILED -> "encounter-failed";
        };
        return namedTitleNotification(key, "encounter", encounterName, NotificationPriority.HIGH);
    }

    public Notification campaignAvailable(String campaignName) {
        return namedTitleNotification(
                "campaign-available",
                "campaign",
                campaignName,
                NotificationPriority.NORMAL
        );
    }

    public Notification campaignActivated(String campaignName) {
        return namedTitleNotification(
                "campaign-activated",
                "campaign",
                campaignName,
                NotificationPriority.NORMAL
        );
    }

    public Notification campaignCompleted(String campaignName) {
        return namedTitleNotification(
                "campaign-completed",
                "campaign",
                campaignName,
                NotificationPriority.HIGH
        );
    }

    public Notification abilityUpgraded(AbilityType abilityType, double before, double after) {
        return new AbilityChatNotification(abilityType, before, after, NotificationPriority.NORMAL);
    }

    public Notification structureDiscovered(StructureType structureType) {
        return namedTitleNotification(
                "structure-discovered",
                "structure",
                GuiTextFormat.formatEnumName(structureType.name()),
                NotificationPriority.NORMAL
        );
    }

    public Notification questCompleted(String questName) {
        return titleNotification("quest-completed", questName, NotificationPriority.HIGH);
    }

    public Notification questUnlocked(String questName) {
        return titleNotification("quest-unlocked", questName, NotificationPriority.NORMAL);
    }

    public Notification questReady(String questName) {
        return titleNotification("quest-ready", questName,  NotificationPriority.HIGH);
    }

    public Notification questActivate(String questName) {
        return titleNotification("quest-activate", questName, NotificationPriority.NORMAL);
    }

    public Notification milestoneReached(String questName, String objectiveTitle, int currentProgress,
                                         int requiredProgress, QuestProgressMileStone milestone) {
        return new QuestChatNotification(
                questName, objectiveTitle, currentProgress, requiredProgress, milestone, NotificationPriority.LOW
        );
    }

    public Notification levelUp(SkillType ability, int levelBefore, int levelAfter) {
        return new TitleNotification(
                net.kyori.adventure.text.Component.text("✦ " + GuiTextFormat.formatEnumName(ability.name())
                        + " Level Up", NamedTextColor.GOLD),
                net.kyori.adventure.text.Component.text("Level " + levelBefore + " → " + levelAfter,
                        NamedTextColor.WHITE),
                Sound.ENTITY_PLAYER_LEVELUP,
                0.3f,
                1.0f,
                NotificationPriority.HIGH
        );
    }

    private Notification titleNotification(String key, String questName, NotificationPriority priority) {
        return namedTitleNotification(key, "quest", questName, priority);
    }

    private Notification namedTitleNotification(
            String key,
            String placeholder,
            String displayName,
            NotificationPriority priority
    ) {
        String path = "notifications." + key + ".";
        TagResolver subject = Placeholder.unparsed(placeholder, displayName);

        return new TitleNotification(
                messageService.getMessage(path + "title", subject),
                messageService.getMessage(path + "subtitle", subject),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                priority
        );
    }
}
