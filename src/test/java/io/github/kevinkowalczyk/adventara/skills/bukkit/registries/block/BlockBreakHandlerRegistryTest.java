package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.Optional;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class BlockBreakHandlerRegistryTest {

    private static final BlockSource SOURCE = new BlockSource(BlockKey.minecraft("oak_log"), true, false);
    private static final SkillExperienceReward REWARD = new SkillExperienceReward(SkillType.WOODCUTTING, 5);

    private final Player player = mock(Player.class);
    private final Block block = mock(Block.class);
    private final BlockBreakHandler matching = mock(BlockBreakHandler.class);
    private final BlockBreakHandler other = mock(BlockBreakHandler.class);

    @Test
    void runsOnlyTheHandlersThatSupportTheRewardOfTheBlock() {
        // Arrange
        when(matching.supports(REWARD)).thenReturn(true);
        var registry = new BlockBreakHandlerRegistry(List.of(other, matching), source -> Optional.of(REWARD));

        // Act
        registry.beforeRecording(player, block, SOURCE);

        // Assert
        verify(matching).handle(player, block, REWARD);
        verify(other, never()).handle(player, block, REWARD);
    }

    @Test
    void runsNoHandlerForABlockWithoutAReward() {
        // Arrange
        var registry = new BlockBreakHandlerRegistry(List.of(matching), source -> Optional.empty());

        // Act
        registry.beforeRecording(player, block, SOURCE);

        // Assert
        verifyNoInteractions(matching);
    }
}
