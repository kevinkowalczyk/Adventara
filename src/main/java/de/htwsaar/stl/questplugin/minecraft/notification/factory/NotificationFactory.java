package de.htwsaar.stl.questplugin.minecraft.notification.factory;

import de.htwsaar.stl.questplugin.events.abilities.AbilityUpgradeEvent;
import de.htwsaar.stl.questplugin.minecraft.notification.chat.AbilityChatNotification;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.minecraft.notification.Notification;
import de.htwsaar.stl.questplugin.minecraft.notification.NotificationPriority;
import de.htwsaar.stl.questplugin.minecraft.notification.chat.QuestChatNotification;
import de.htwsaar.stl.questplugin.minecraft.notification.messages.MessageService;
import de.htwsaar.stl.questplugin.minecraft.notification.title.TitleNotification;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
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

    public Notification campaignAvailable(String campaignName) {
        return campaignTitleNotification(
                "campaign-available",
                campaignName,
                NotificationPriority.NORMAL
        );
    }

    public Notification campaignActivated(String campaignName) {
        return campaignTitleNotification(
                "campaign-activated",
                campaignName,
                NotificationPriority.NORMAL
        );
    }

    public Notification campaignCompleted(String campaignName) {
        return campaignTitleNotification(
                "campaign-completed",
                campaignName,
                NotificationPriority.HIGH
        );
    }

    public Notification abilityUpgraded(AbilityType abilityType, double before, double after) {
        return new AbilityChatNotification(abilityType, before, after, NotificationPriority.NORMAL);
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
                net.kyori.adventure.text.Component.text(ability + " Level up!", NamedTextColor.GREEN),
                net.kyori.adventure.text.Component.text(levelBefore + " ➜ " + levelAfter, NamedTextColor.GOLD),
                Sound.ENTITY_PLAYER_LEVELUP,
                0.3f,
                1.0f,
                NotificationPriority.HIGH
        );
    }

    private Notification titleNotification(String key, String questName, NotificationPriority priority) {
        String path = "notifications." + key + ".";

        TagResolver quest = Placeholder.unparsed("quest", questName);

        return new TitleNotification(
                messageService.getMessage(path + "title", quest),
                messageService.getMessage(path + "subtitle", quest),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                priority
        );
    }

    private Notification campaignTitleNotification(
            String key,
            String campaignName,
            NotificationPriority priority
    ) {
        String path = "notifications." + key + ".";
        TagResolver campaign = Placeholder.unparsed("campaign", campaignName);

        return new TitleNotification(
                messageService.getMessage(path + "title", campaign),
                messageService.getMessage(path + "subtitle", campaign),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                priority
        );
    }
}
