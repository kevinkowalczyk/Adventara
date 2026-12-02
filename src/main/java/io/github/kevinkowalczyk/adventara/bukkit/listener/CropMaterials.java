package io.github.kevinkowalczyk.adventara.bukkit.listener;

import org.bukkit.Material;

import java.util.EnumSet;
import java.util.Set;

final class CropMaterials {

    private static final Set<Material> CROPS = EnumSet.of(
            Material.WHEAT,
            Material.CARROTS,
            Material.POTATOES,
            Material.BEETROOTS,
            Material.NETHER_WART
    );

    private CropMaterials() {
    }

    static boolean contains(Material material) {
        return CROPS.contains(material);
    }
}
