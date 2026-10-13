package de.htwsaar.stl.adventara.skills.bukkit.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitMessages.plainMessage;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.htwsaar.stl.adventara.bukkit.BukkitPlatformTaskScheduler;
import de.htwsaar.stl.adventara.bukkit.VaultHook;
import de.htwsaar.stl.adventara.skills.application.model.SkillProgress;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.testsupport.RecordingCommandPorts;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.TestVaultPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;

class SkillCommandTest extends MockBukkitTestBase {

    @Test
    void noProviderOrMissingPermissionDeniesAccess() {
        var port = new RecordingCommandPorts.Skills();
        var hook = new VaultHook();
        var dispatcher = dispatcher(port, hook);
        var player = server.addPlayer("Viewer");
        var source = CommandSourceStackMock.from(player);
        assertThatThrownBy(() -> dispatcher.execute("skill Viewer", source))
                .isInstanceOf(CommandSyntaxException.class);
        registerPermissions(hook);
        assertThatThrownBy(() -> dispatcher.execute("skill Viewer", source))
                .isInstanceOf(CommandSyntaxException.class);
        assertThat(port.calls).isEmpty();
        assertThat(port.reads).isEmpty();
    }

    @Test
    void readPermissionShowsLoadedSkillStatsAndCannotSetLevel() throws Exception {
        var player = server.addPlayer("Viewer");
        player.addAttachment(plugin, "adventara.skill.get", true);
        var port = new RecordingCommandPorts.Skills();
        port.progress = List.of(new SkillProgress(SkillType.MINING, 3, 0, 100));
        var hook = new VaultHook();
        registerPermissions(hook);
        var dispatcher = dispatcher(port, hook);
        var source = CommandSourceStackMock.from(player);
        assertThat(dispatcher.execute("skill Viewer", source)).isEqualTo(1);
        server.getScheduler().performTicks(2);
        assertThat(port.reads).containsExactly(player.getUniqueId());
        assertThat(plainMessage(player)).isEqualTo("Skills — Viewer");
        assertThat(plainMessage(player)).isEmpty();
        assertThat(plainMessage(player)).contains("MINING", "Level: 3", "(0%)");
        assertThatThrownBy(() -> dispatcher.execute("skill Viewer MINING 4", source))
                .isInstanceOf(CommandSyntaxException.class);
        assertThat(port.calls).isEmpty();
    }

    @Test
    void setPermissionValidatesArgumentsAndDelegatesLevelChange() throws Exception {
        var player = server.addPlayer("Operator");
        assertThat(player.disconnect()).isTrue();
        assertThat(player.reconnect()).isTrue();
        player.addAttachment(plugin, "adventara.skill.get", true);
        player.addAttachment(plugin, "adventara.skill.set", true);
        var port = new RecordingCommandPorts.Skills();
        var hook = new VaultHook();
        registerPermissions(hook);
        var dispatcher = dispatcher(port, hook);
        var source = CommandSourceStackMock.from(player);
        assertThat(dispatcher.execute("skill Operator MINING 4", source)).isEqualTo(1);
        server.getScheduler().performTicks(2);
        assertThat(port.calls).containsExactly(new RecordingCommandPorts.Skills.Call(
                player.getUniqueId(), SkillType.MINING, 4));
        assertThat(plainMessage(player)).isEqualTo("Level of Operator for MINING was set to 4.");
        assertThat(dispatcher.execute("skill Operator unknown 4", source)).isZero();
        assertThat(plainMessage(player)).isEqualTo("Unknown skill: unknown");
        assertThat(dispatcher.execute("skill Missing MINING 4", source)).isZero();
        assertThat(plainMessage(player)).isEqualTo("Player not found: Missing");
        assertThatThrownBy(() -> dispatcher.execute("skill Operator MINING 0", source))
                .isInstanceOf(CommandSyntaxException.class);
        assertThat(port.calls).hasSize(1);
    }

    private void registerPermissions(VaultHook hook) {
        server.getServicesManager().register(Permission.class, new TestVaultPermission(),
                plugin, ServicePriority.Normal);
        hook.setupPermission();
    }

    private CommandDispatcher<CommandSourceStack> dispatcher(
            RecordingCommandPorts.Skills port, VaultHook hook) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        dispatcher.getRoot().addChild(new SkillCommand(new BukkitPlatformTaskScheduler(plugin),
                port, port, hook).createCommand());
        return dispatcher;
    }
}
