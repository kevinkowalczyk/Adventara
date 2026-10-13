package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusAdministration;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.skills.application.model.ActivationOutcome;
import de.htwsaar.stl.adventara.skills.application.model.ActivationResult;
import de.htwsaar.stl.adventara.skills.application.model.SkillProgress;
import de.htwsaar.stl.adventara.skills.application.port.inbound.AbilityActivationUseCase;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillAdministration;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillProgressQuery;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Deterministic outcomes and recorded neutral arguments for command contracts. */
public final class RecordingCommandPorts {
    private RecordingCommandPorts() { }

    public static final class QuestAdministration implements QuestStatusAdministration {
        public record Call(UUID player, String quest, QuestStatus status) { }
        public final List<Call> calls = new ArrayList<>();
        public boolean known = true;
        @Override public boolean forceStatus(UUID player, String quest, QuestStatus status) {
            calls.add(new Call(player, quest, status));
            return known;
        }
    }

    public static final class Activation implements AbilityActivationUseCase {
        public record Call(UUID player, AbilityType ability) { }
        public final List<Call> calls = new ArrayList<>();
        public ActivationOutcome outcome = ActivationOutcome.of(ActivationResult.ACTIVATED);
        @Override public ActivationOutcome activate(UUID player, AbilityType ability) {
            calls.add(new Call(player, ability));
            return outcome;
        }
        @Override public Set<AbilityType> activatableAbilities() {
            return Set.of(AbilityType.SUPER_BREAKER);
        }
    }

    public static final class Skills implements SkillAdministration, SkillProgressQuery {
        public record Call(UUID player, SkillType skill, int level) { }
        public final List<Call> calls = new ArrayList<>();
        public final List<UUID> reads = new ArrayList<>();
        public List<SkillProgress> progress = List.of();
        @Override public void setLevel(UUID player, SkillType skill, int level) {
            calls.add(new Call(player, skill, level));
        }
        @Override public List<SkillProgress> progressOf(UUID player) { return loadedProgressOf(player); }
        @Override public SkillProgress progressOf(UUID player, SkillType skill) {
            return progress.stream().filter(value -> value.skillType() == skill).findFirst()
                    .orElse(new SkillProgress(skill, 1, 0, 100));
        }
        @Override public List<SkillProgress> loadedProgressOf(UUID player) {
            reads.add(player);
            return progress;
        }
    }
}
