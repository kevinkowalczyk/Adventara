package io.github.kevinkowalczyk.adventara.notification.application.model;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.time.Duration;
import java.util.Objects;

/** Immutable, presentation-neutral data describing feedback for a player. */
public sealed interface Notification permits Notification.ConfiguredTitle,
        Notification.GuidedTitle,
        Notification.ReadyQuestsWelcome,
        Notification.AchievementUnlocked,
        Notification.LevelUp,
        Notification.AbilityUpgrade,
        Notification.QuestMilestone,
        Notification.EncounterStartFeedback {

    Duration TITLE_DURATION = Duration.ofMillis(2400);
    Duration CHAT_DURATION = Duration.ofMillis(350);

    /**
     * Returns the relative queue priority; high-priority feedback is selected before normal and
     * low-priority feedback.
     *
     * @return relative priority used to select the next pending notification
     */
    NotificationPriority priority();

    /**
     * Returns the time reserved for this notification before the coordinator adds its queue gap.
     *
     * @return reserved display duration; this value does not schedule or render anything
     */
    Duration displayDuration();

    /** A title whose text, subject placeholder, and sound are resolved from message configuration.
     *
     * @param key configured title template key
     * @param subjectPlaceholder placeholder name receiving the display name
     * @param displayName literal display name inserted for the subject
     * @param priority ordering priority
     */
    record ConfiguredTitle(
            String key,
            String subjectPlaceholder,
            String displayName,
            NotificationPriority priority) implements Notification {

        public ConfiguredTitle {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(subjectPlaceholder, "subjectPlaceholder");
            Objects.requireNonNull(displayName, "displayName");
            Objects.requireNonNull(priority, "priority");
        }

        @Override
        public Duration displayDuration() {
            return TITLE_DURATION;
        }
    }

    /** A configured transition title enriched with one current next-step sentence.
     *
     * @param key configured title template key
     * @param subjectPlaceholder placeholder receiving the literal subject display name
     * @param displayName literal quest or campaign display name
     * @param guidance concise current action rendered alongside the configured title
     * @param priority ordering priority in the normal notification queue
     */
    record GuidedTitle(
            String key,
            String subjectPlaceholder,
            String displayName,
            String guidance,
            NotificationPriority priority) implements Notification {

        public GuidedTitle {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(subjectPlaceholder, "subjectPlaceholder");
            Objects.requireNonNull(displayName, "displayName");
            Objects.requireNonNull(guidance, "guidance");
            Objects.requireNonNull(priority, "priority");
        }

        @Override
        public Duration displayDuration() {
            return TITLE_DURATION;
        }
    }

    /** Achievement title data; its rank label is resolved from the configured rank template.
     *
     * @param name literal achievement display name
     * @param rank rank whose configured label is rendered
     */
    record AchievementUnlocked(String name, AchievementRank rank) implements Notification {

        public AchievementUnlocked {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(rank, "rank");
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.HIGH;
        }

        @Override
        public Duration displayDuration() {
            return TITLE_DURATION;
        }
    }

    /** Skill level transition shown as a title.
     *
     * @param skill skill whose level changed
     * @param before previous level
     * @param after new level
     */
    record LevelUp(SkillType skill, int before, int after) implements Notification {

        public LevelUp {
            Objects.requireNonNull(skill, "skill");
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.HIGH;
        }

        @Override
        public Duration displayDuration() {
            return TITLE_DURATION;
        }
    }

    /** Ability value transition shown in chat.
     *
     * @param ability ability whose value changed
     * @param before previous value
     * @param after new value
     */
    record AbilityUpgrade(AbilityType ability, double before, double after) implements Notification {

        public AbilityUpgrade {
            Objects.requireNonNull(ability, "ability");
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.NORMAL;
        }

        @Override
        public Duration displayDuration() {
            return CHAT_DURATION;
        }
    }

    /** Quest objective progress milestone shown in chat.
     *
     * @param questName quest display name
     * @param objectiveTitle objective display name
     * @param currentProgress current objective progress
     * @param requiredProgress required objective progress
     * @param milestone reached progress milestone
     */
    record QuestMilestone(
            String questName,
            String objectiveTitle,
            int currentProgress,
            int requiredProgress,
            QuestProgressMileStone milestone) implements Notification {

        public QuestMilestone {
            Objects.requireNonNull(questName, "questName");
            Objects.requireNonNull(objectiveTitle, "objectiveTitle");
            Objects.requireNonNull(milestone, "milestone");
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.LOW;
        }

        @Override
        public Duration displayDuration() {
            return CHAT_DURATION;
        }
    }

    /**
     * Login summary shown only when rewards are waiting to be claimed.
     *
     * @param count positive number of ready quests in the loaded state
     */
    record ReadyQuestsWelcome(int count) implements Notification {

        public ReadyQuestsWelcome {
            if (count <= 0) {
                throw new IllegalArgumentException("count must be positive");
            }
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.NORMAL;
        }

        @Override
        public Duration displayDuration() {
            return CHAT_DURATION;
        }
    }

    /** Feedback about whether an encounter could be started.
     *
     * @param result start result mapped to player feedback
     */
    record EncounterStartFeedback(EncounterStartResult result) implements Notification {

        public EncounterStartFeedback {
            Objects.requireNonNull(result, "result");
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.NORMAL;
        }

        @Override
        public Duration displayDuration() {
            return Duration.ZERO;
        }
    }
}
