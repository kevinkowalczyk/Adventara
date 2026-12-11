package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.service.CampaignRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueQuestMenuQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueQuestOfferQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueSelectionQueryService;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.service.QuestRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.application.service.SkillRewardCatalogQueryService;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Fixed-point reachability using production requirements and selected, visible dialogue routes. */
final class StoryReachability {
    private final BundledContent content;
    private final Set<QuestId> completed = new HashSet<>();
    private final Map<CampaignId, CampaignStatus> campaigns = new HashMap<>();
    private final Map<SkillType, Integer> skills = new EnumMap<>(SkillType.class);
    private final QuestRequirementEvaluator requirements = new QuestRequirementEvaluator();
    private final DialogueQuestOfferQueryService offers;
    private final DialogueSelectionQueryService selection;
    private final DialogueQuestMenuQueryService menus;
    private final UUID player = UUID.randomUUID();

    StoryReachability(BundledContent content) {
        this.content = content;
        var definitions = content.npcDialogues();
        offers = new DialogueQuestOfferQueryService(definitions, ignored -> snapshot());
        selection = new DialogueSelectionQueryService(ignored -> snapshot(), definitions);
        menus = new DialogueQuestMenuQueryService(definitions);
        for (SkillType skill : SkillType.values()) { skills.put(skill, 1); }
    }

    Set<QuestId> completeReachable() {
        boolean changed;
        do {
            changed = false;
            for (var campaign : content.campaigns) {
                if (!campaigns.containsKey(campaign.getId())
                        && CampaignRequirementEvaluator.areMet(campaign, campaigns)) {
                    campaigns.put(campaign.getId(), CampaignStatus.IN_PROGRESS);
                    changed = true;
                }
            }
            for (Quest quest : content.quests.values()) {
                if (!completed.contains(quest.id()) && inScope(quest) && reachable(quest)) {
                    completed.add(quest.id());
                    changed = true;
                }
            }
            for (var campaign : content.campaigns) {
                if (campaigns.get(campaign.getId()) == CampaignStatus.IN_PROGRESS
                        && completed.contains(campaign.getCompletion().getFinalQuest())) {
                    campaigns.put(campaign.getId(), CampaignStatus.COMPLETED);
                    changed = true;
                }
            }
            if (!changed) { changed = trainMissingSkills(); }
        } while (changed);
        return Set.copyOf(completed);
    }

    Set<CampaignId> completedCampaigns() {
        Set<CampaignId> result = new HashSet<>();
        campaigns.forEach((id, status) -> { if (status == CampaignStatus.COMPLETED) { result.add(id); } });
        return result;
    }

    private boolean inScope(Quest quest) {
        return content.campaigns.stream().filter(campaign -> campaign.getQuests().contains(quest.id()))
                .allMatch(campaign -> campaigns.containsKey(campaign.getId()));
    }

    private boolean reachable(Quest quest) {
        if (quest.method() == Availability.DEFAULT && met(quest, Optional.empty())) { return true; }
        for (var npc : content.npcs) {
            if (!met(quest, Optional.of(npc.id()))) { continue; }
            if (offers.findReachableOffers(player, npc.id()).stream()
                    .anyMatch(offer -> offer.questId().equals(quest.id()))) { return true; }
            if (quest.method() == Availability.DEFAULT && (!selection.hasSelectedDialogue(snapshot(), npc.id())
                    || menus.isReachable(snapshot(), npc.id()))) { return true; }
        }
        return false;
    }

    private boolean met(Quest quest, Optional<NpcId> npcId) {
        return requirements.areMet(quest.requirements(), new RequirementContext(completed, skillSnapshots(), npcId));
    }

    private List<SkillSnapshot> skillSnapshots() {
        return skills.entrySet().stream().map(entry -> new SkillSnapshot(entry.getValue(), 0, entry.getKey())).toList();
    }

    private ConditionContext snapshot() {
        Map<QuestId, QuestStatus> statuses = new HashMap<>();
        content.quests.keySet().forEach(id -> statuses.put(id, completed.contains(id)
                ? QuestStatus.COMPLETED : QuestStatus.LOCKED));
        Map<EncounterId, EncounterStatus> encounters = new HashMap<>();
        content.encounters.forEach(encounter -> encounters.put(EncounterId.of(encounter.getId()), EncounterStatus.INCOMPLETE));
        return new ConditionContext(statuses, skillSnapshots(), encounters);
    }

    private boolean trainMissingSkills() {
        boolean trained = false;
        var sources = new SkillRewardCatalogQueryService(java.util.List.of());
        for (Quest quest : content.quests.values()) {
            if (completed.contains(quest.id()) || !inScope(quest)) { continue; }
            for (var requirement : quest.requirements()) {
                if (requirement instanceof SkillLevelRequirement level && skills.get(level.skill()) < level.level()
                        && !sources.topSources(level.skill(), skills.get(level.skill()), 1).isEmpty()) {
                    skills.put(level.skill(), level.level());
                    trained = true;
                }
            }
        }
        return trained;
    }
}
