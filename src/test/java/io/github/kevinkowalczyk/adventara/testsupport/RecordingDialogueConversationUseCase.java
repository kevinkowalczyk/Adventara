package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueStartResult;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Records neutral inputs and lifecycle requests received from dialogue adapters. */
public final class RecordingDialogueConversationUseCase implements DialogueConversationUseCase {
    private final List<Start> starts = new ArrayList<>();
    private final List<InputCall> inputs = new ArrayList<>();
    private final List<UUID> ended = new ArrayList<>();
    private DialogueStartResult startResult = DialogueStartResult.NO_DIALOGUE;

    public void startResult(DialogueStartResult result) {
        startResult = result;
    }

    @Override
    public DialogueStartResult start(UUID player, NpcId npcId, DialogueInput heldInput) {
        starts.add(new Start(player, npcId, heldInput));
        return startResult;
    }

    @Override
    public void handleInput(UUID player, DialogueInput input) {
        inputs.add(new InputCall(player, input));
    }

    @Override
    public void endCurrent(UUID player) {
        ended.add(player);
    }

    public List<Start> starts() {
        return List.copyOf(starts);
    }

    public List<InputCall> inputs() {
        return List.copyOf(inputs);
    }

    public List<UUID> ended() {
        return List.copyOf(ended);
    }

    public record Start(UUID player, NpcId npcId, DialogueInput heldInput) {}

    public record InputCall(UUID player, DialogueInput input) {}
}

