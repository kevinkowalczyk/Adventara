package de.htwsaar.stl.adventara.skills.application.port.inbound;

import de.htwsaar.stl.adventara.skills.domain.model.SkillSnapshot;
import java.util.List;
import java.util.UUID;

/** Immutable skill snapshots for features that evaluate conditions on a player's skills. */
public interface SkillSnapshotQuery {
    /**
     * @param player player whose skills are read
     * @return snapshots of the cached skills in {@code SkillType} order; skills that are not
     *         loaded are absent
     */
    List<SkillSnapshot> snapshotsOf(UUID player);
}
