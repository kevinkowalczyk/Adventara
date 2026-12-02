package io.github.kevinkowalczyk.adventara.notification.application.service;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import org.springframework.stereotype.Component;

/** Creates immutable notification data from application events. */
@Component
public class NotificationFactory {

    /** Creates an achievement notice retaining its configured rank key and literal display name. */
    public Notification achievementUnlocked(String name, AchievementRank rank) {
        return new Notification.AchievementUnlocked(name, rank);
    }

    /** Creates the configured title for the final result of one encounter attempt. */
    public Notification encounterFinished(String encounterName, EncounterOutcome outcome) {
        String key = switch (outcome) {
            case COMPLETED -> "encounter-completed";
            case FAILED -> "encounter-failed";
        };
        return configuredTitle(key, "encounter", encounterName, NotificationPriority.HIGH);
    }

    /** Creates the configured title for a newly available campaign. */
    public Notification campaignAvailable(String campaignName) {
        return configuredTitle("campaign-available", "campaign", campaignName,
                NotificationPriority.NORMAL);
    }

    /** Creates the configured title for an activated campaign. */
    public Notification campaignActivated(String campaignName) {
        return configuredTitle("campaign-activated", "campaign", campaignName,
                NotificationPriority.NORMAL);
    }

    /** Creates the configured title for a completed campaign. */
    public Notification campaignCompleted(String campaignName) {
        return configuredTitle("campaign-completed", "campaign", campaignName,
                NotificationPriority.HIGH);
    }

    /** Creates the configured title for a deliberate tracked-campaign change. */
    public Notification campaignTrackingChanged(String campaignName) {
        return configuredTitle("campaign-tracking-changed", "campaign", campaignName,
                NotificationPriority.NORMAL);
    }

    /** Creates chat feedback for an ability value change. */
    public Notification abilityUpgraded(AbilityType abilityType, double before, double after) {
        return new Notification.AbilityUpgrade(abilityType, before, after);
    }

    /** Creates the configured title for a newly discovered structure. */
    public Notification structureDiscovered(StructureType structureType) {
        return configuredTitle("structure-discovered", "structure", structureType.name(),
                NotificationPriority.NORMAL);
    }

    /** Creates the configured title for a completed quest. */
    public Notification questCompleted(String questName) {
        return questTitle("quest-completed", questName, NotificationPriority.HIGH);
    }

    /** Creates the configured title for an unlocked quest. */
    public Notification questUnlocked(String questName) {
        return questTitle("quest-unlocked", questName, NotificationPriority.NORMAL);
    }

    /** Creates the configured title for a ready quest. */
    public Notification questReady(String questName) {
        return questTitle("quest-ready", questName, NotificationPriority.HIGH);
    }

    /** Creates an existing configured transition title with one current guidance sentence. */
    public Notification guidedTitle(String key, String subjectPlaceholder, String displayName,
                                    String guidance, NotificationPriority priority) {
        return new Notification.GuidedTitle(key, subjectPlaceholder, displayName, guidance,
                priority);
    }

    /** Creates the configured title for an activated quest. */
    public Notification questActivate(String questName) {
        return questTitle("quest-activate", questName, NotificationPriority.NORMAL);
    }

    /** Creates chat feedback for an objective progress milestone. */
    public Notification milestoneReached(String questName, String objectiveTitle,
                                         int currentProgress, int requiredProgress,
                                         QuestProgressMileStone milestone) {
        return new Notification.QuestMilestone(questName, objectiveTitle, currentProgress,
                requiredProgress, milestone);
    }

    /** Creates the established title for a skill level increase. */
    public Notification levelUp(SkillType skill, int levelBefore, int levelAfter) {
        return new Notification.LevelUp(skill, levelBefore, levelAfter);
    }

    /** Creates encounter-start feedback with no reserved display time. */
    public Notification encounterStartFeedback(EncounterStartResult result) {
        return new Notification.EncounterStartFeedback(result);
    }

    /** Preserves the template identity and plain subject value for adapter rendering. */
    private Notification configuredTitle(String key, String subjectPlaceholder,
                                          String displayName, NotificationPriority priority) {
        return new Notification.ConfiguredTitle(key, subjectPlaceholder, displayName, priority);
    }

    /** Uses the shared quest placeholder for configured quest titles. */
    private Notification questTitle(String key, String questName, NotificationPriority priority) {
        return configuredTitle(key, "quest", questName, priority);
    }
}
