package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.AbilityChatNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.ReadyQuestsWelcomeNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat.QuestChatNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title.TitleNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title.GuidedTitleNotification;
import io.github.kevinkowalczyk.adventara.notification.bukkit.messages.MessageService;
import java.time.Duration;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Renders neutral notification data into Bukkit and Adventure output. */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class NotificationPresenter {

    private final MessageService messageService;

    /**
     * Converts neutral notification data into Bukkit-specific output.
     *
     * @param notification immutable neutral notification
     * @return rendered output ready to send in the recipient's execution context
     */
    public RenderedNotification render(Notification notification) {
        return switch (notification) {
            case Notification.ConfiguredTitle title -> configuredTitle(title);
            case Notification.GuidedTitle title -> guidedTitle(title);
            case Notification.ReadyQuestsWelcome welcome ->
                    new ReadyQuestsWelcomeNotification(welcome.count());
            case Notification.AchievementUnlocked achievement -> achievementUnlocked(achievement);
            case Notification.LevelUp levelUp -> levelUp(levelUp);
            case Notification.AbilityUpgrade upgrade -> new AbilityChatNotification(
                    upgrade.ability(), upgrade.before(), upgrade.after(), upgrade.priority());
            case Notification.QuestMilestone milestone -> new QuestChatNotification(
                    milestone.questName(), milestone.objectiveTitle(), milestone.currentProgress(),
                    milestone.requiredProgress(), milestone.milestone(), milestone.priority());
            case Notification.EncounterStartFeedback feedback -> encounterStartFeedback(feedback);
        };
    }

    /** Resolves a configured title and keeps its subject literal under MiniMessage. */
    private RenderedNotification configuredTitle(Notification.ConfiguredTitle notification) {
        String displayName = notification.displayName();
        if (notification.key().equals("structure-discovered")) {
            displayName = GuiTextFormat.formatEnumName(displayName);
        }
        String path = "notifications." + notification.key() + ".";
        TagResolver subject = Placeholder.unparsed(notification.subjectPlaceholder(), displayName);
        return title(path, subject, notification.priority());
    }

    /** Keeps a transition's configured title and renders its next step as a separate chat hint. */
    private RenderedNotification guidedTitle(Notification.GuidedTitle notification) {
        TagResolver subject = Placeholder.unparsed(
                notification.subjectPlaceholder(), notification.displayName());
        String path = "notifications." + notification.key() + ".";
        TitleNotification title = new TitleNotification(
                messageService.getMessage(path + "title", subject),
                messageService.getMessage(path + "subtitle", subject),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                notification.priority());
        return new GuidedTitleNotification(title, notification.guidance());
    }

    /** Resolves the configured rank component separately from the literal achievement name. */
    private RenderedNotification achievementUnlocked(Notification.AchievementUnlocked notification) {
        String path = "notifications.achievement-unlocked.";
        TagResolver subject = Placeholder.unparsed("achievement", notification.name());
        TagResolver displayRank = Placeholder.component("rank", messageService.getMessage(
                path + "ranks." + notification.rank().name().toLowerCase(Locale.ROOT)));
        return new TitleNotification(
                messageService.getMessage(path + "title", subject, displayRank),
                messageService.getMessage(path + "subtitle", subject, displayRank),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                notification.priority());
    }

    /** Preserves the established level-up title, colors, sound, and volume. */
    private RenderedNotification levelUp(Notification.LevelUp notification) {
        String skillName = GuiTextFormat.formatEnumName(notification.skill().name());
        return new TitleNotification(
                Component.text("✦ " + skillName + " Level Up", NamedTextColor.GOLD),
                Component.text("Level " + notification.before() + " → " + notification.after(),
                        NamedTextColor.WHITE),
                Sound.ENTITY_PLAYER_LEVELUP,
                0.3f,
                1.0f,
                notification.priority());
    }

    /** Builds the compact encounter-start chat message for the result. */
    private RenderedNotification encounterStartFeedback(Notification.EncounterStartFeedback feedback) {
        Component message = switch (feedback.result()) {
            case STARTED -> Component.text(
                    "The attack has begun. Defend the area!", NamedTextColor.GOLD);
            case ALREADY_RUNNING -> Component.text(
                    "Someone is already defending this area. Try again later.", NamedTextColor.YELLOW);
            case UNKNOWN_ENCOUNTER, FAILED -> Component.text(
                    "The attack could not be started. Please try again later.", NamedTextColor.RED);
            case ABORTED -> Component.text("The attack was cancelled.", NamedTextColor.GRAY);
        };
        return new EncounterStartMessage(message);
    }

    /** Applies the configured title/subtitle and optional sound values for one template path. */
    private RenderedNotification title(String path, TagResolver subject,
                                       NotificationPriority priority) {
        return new TitleNotification(
                messageService.getMessage(path + "title", subject),
                messageService.getMessage(path + "subtitle", subject),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                priority);
    }

    private record EncounterStartMessage(Component message) implements RenderedNotification {

        @Override
        public void send(Player player) {
            player.sendMessage(message);
        }

        @Override
        public Duration displayDuration() {
            return Duration.ZERO;
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.NORMAL;
        }
    }
}
