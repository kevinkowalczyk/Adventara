package io.github.kevinkowalczyk.adventara.npc.application.model;

import java.util.Objects;

/** Actual outcome of a presentation operation; detail supplies a diagnostic message. */
public record NpcPresentationResult(NpcPresentationStatus status, String detail) {

    public NpcPresentationResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(detail, "detail");
    }

    public static NpcPresentationResult created() {
        return new NpcPresentationResult(NpcPresentationStatus.CREATED, "NPC created");
    }

    public static NpcPresentationResult alreadyPresent() {
        return new NpcPresentationResult(NpcPresentationStatus.ALREADY_PRESENT, "NPC already present");
    }

    public static NpcPresentationResult removed() {
        return new NpcPresentationResult(NpcPresentationStatus.REMOVED, "NPC removed");
    }

    public static NpcPresentationResult alreadyAbsent() {
        return new NpcPresentationResult(NpcPresentationStatus.ALREADY_ABSENT, "NPC already absent");
    }

    public static NpcPresentationResult worldUnavailable() {
        return new NpcPresentationResult(NpcPresentationStatus.WORLD_UNAVAILABLE, "World not found");
    }

    public static NpcPresentationResult failed(String detail) {
        return new NpcPresentationResult(NpcPresentationStatus.FAILED, detail);
    }
}
