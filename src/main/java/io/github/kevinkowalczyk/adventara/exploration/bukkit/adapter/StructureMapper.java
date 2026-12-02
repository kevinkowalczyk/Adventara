package io.github.kevinkowalczyk.adventara.exploration.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.exploration.domain.StructureKeys;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructurePieceBounds;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.generator.structure.Structure;
import org.bukkit.util.BoundingBox;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class StructureMapper {

    private static final Map<Structure, StructureType> TYPES = Map.ofEntries(
            Map.entry(Structure.ANCIENT_CITY, StructureType.ANCIENT_CITY),
            Map.entry(Structure.VILLAGE_DESERT, StructureType.VILLAGE),
            Map.entry(Structure.VILLAGE_PLAINS, StructureType.VILLAGE),
            Map.entry(Structure.VILLAGE_SAVANNA, StructureType.VILLAGE),
            Map.entry(Structure.VILLAGE_SNOWY, StructureType.VILLAGE),
            Map.entry(Structure.VILLAGE_TAIGA, StructureType.VILLAGE)
    );

    /**
     * Converts a Paper structure into its quest-facing representation.
     * Unsupported structures are ignored.
     */
    public Optional<StructureLocation> map(GeneratedStructure generatedStructure) {
        StructureType type = TYPES.get(generatedStructure.getStructure());
        if (type == null) {
            return Optional.empty();
        }

        BoundingBox bounds = generatedStructure.getBoundingBox();
        int originX = (int) Math.floor(bounds.getMinX());
        int originZ = (int) Math.floor(bounds.getMinZ());

        List<StructurePieceBounds> pieces = generatedStructure.getPieces().stream()
                .map(piece -> mapBounds(piece.getBoundingBox()))
                .toList();

        if (pieces.isEmpty()) {
            pieces = List.of(mapBounds(bounds));
        }

        return Optional.of(new StructureLocation(
                type,
                StructureKeys.of(originX, originZ),
                pieces
        ));
    }

    private StructurePieceBounds mapBounds(BoundingBox bounds) {
        return new StructurePieceBounds(
                bounds.getMinX(),
                bounds.getMinY(),
                bounds.getMinZ(),
                bounds.getMaxX(),
                bounds.getMaxY(),
                bounds.getMaxZ()
        );
    }
}
