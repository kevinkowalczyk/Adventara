package de.htwsaar.stl.adventara.debug.bukkit;

import static org.assertj.core.api.Assertions.assertThat;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitMessages.plainMessage;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.htwsaar.stl.adventara.bukkit.VaultHook;
import de.htwsaar.stl.adventara.debug.PlayerDebugLogger;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.TestVaultPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.plugin.ServicePriority;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;

class DebugCommandTest extends MockBukkitTestBase {

    @Test
    void absentProviderAndDeniedPermissionRejectCommand() {
        var hook = new VaultHook();
        var logger = logger();
        var dispatcher = dispatcher(logger, hook);
        var player = server.addPlayer();
        var source = CommandSourceStackMock.from(player);
        assertThatThrownBy(() -> dispatcher.execute("playerdebug ALL", source))
                .isInstanceOf(CommandSyntaxException.class);
        registerPermissions(hook);
        assertThatThrownBy(() -> dispatcher.execute("playerdebug ALL", source))
                .isInstanceOf(CommandSyntaxException.class);
        assertThat(logger.isEnabled(player.getUniqueId())).isFalse();
    }

    @Test
    void modesAndPlayerSelectionChangeLoggingAndSendFeedback() throws Exception {
        var player = server.addPlayer("Operator");
        player.addAttachment(plugin, "adventara.debug.set", true);
        var target = server.addPlayer("Target");
        var logger = logger();
        var hook = new VaultHook();
        registerPermissions(hook);
        var dispatcher = dispatcher(logger, hook);
        var source = CommandSourceStackMock.from(player);
        dispatcher.execute("playerdebug ALL", source);
        assertThat(logger.isEnabled(target.getUniqueId())).isTrue();
        assertThat(plainMessage(player)).isEqualTo("Player debug logging is now enabled for all players.");
        dispatcher.execute("playerdebug SELECTED", source);
        assertThat(logger.isEnabled(target.getUniqueId())).isFalse();
        assertThat(plainMessage(player)).isEqualTo("Player debug logging is now limited to selected players.");
        dispatcher.execute("playerdebug add Target", source);
        assertThat(logger.isEnabled(target.getUniqueId())).isTrue();
        assertThat(plainMessage(player)).isEqualTo("Player debug logging enabled for Target.");
        dispatcher.execute("playerdebug remove Target", source);
        assertThat(logger.isEnabled(target.getUniqueId())).isFalse();
        assertThat(plainMessage(player)).isEqualTo("Player debug logging disabled for Target.");
        assertThat(dispatcher.execute("playerdebug add Missing", source)).isZero();
        assertThat(plainMessage(player)).contains("'Missing' is not online");
        dispatcher.execute("playerdebug OFF", source);
        assertThat(plainMessage(player)).isEqualTo("Player debug logging is now disabled.");
        assertThat(logger.isEnabled(player.getUniqueId())).isFalse();
    }

    private PlayerDebugLogger logger() {
        return new PlayerDebugLogger(new GreenrobotDomainEventSubscriptions(EventBus.builder().build()));
    }

    private void registerPermissions(VaultHook hook) {
        server.getServicesManager().register(Permission.class, new TestVaultPermission(),
                plugin, ServicePriority.Normal);
        hook.setupPermission();
    }

    private CommandDispatcher<CommandSourceStack> dispatcher(PlayerDebugLogger logger, VaultHook hook) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        dispatcher.getRoot().addChild(new DebugCommand(logger, hook).createCommand());
        return dispatcher;
    }
}
