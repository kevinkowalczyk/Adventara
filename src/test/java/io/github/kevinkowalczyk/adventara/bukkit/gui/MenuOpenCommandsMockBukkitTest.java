package io.github.kevinkowalczyk.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.AchievementCommand;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.command.OpenCampaignMenuCommand;
import io.github.kevinkowalczyk.adventara.questui.bukkit.commands.OpenQuestsMenuCommand;
import io.github.kevinkowalczyk.adventara.skills.bukkit.commands.OpenSkillsMenuCommand;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingAchievementMenuController;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingCampaignMenuController;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.RecordingSkillMenuController;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;

class MenuOpenCommandsMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class OpenCommands {

        @Test
        void questCampaignSkillAndAchievementCommandsReachTheirMenuEntryPoints() throws Exception {
            // Arrange
            var player = server.addPlayer("MenuPlayer");
            var journal = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
            var navigator = MenuTestSupport.navigator(journal);
            var campaignController = new RecordingCampaignMenuController();
            var skillController = new RecordingSkillMenuController();
            var achievementController = new RecordingAchievementMenuController();

            // Act
            int quests = execute("quests", new OpenQuestsMenuCommand(navigator,
                    new TestPlatformTaskScheduler()).createCommand(), player);
            int campaigns = execute("campaigns", new OpenCampaignMenuCommand(campaignController,
                    new TestPlatformTaskScheduler()).createCommand(), player);
            var skillsCommand = new OpenSkillsMenuCommand(skillController).createCommand();
            int skills = execute("skills", skillsCommand, player);
            int achievements = execute("achievements", new AchievementCommand(achievementController)
                    .createCommand(), player);

            // Assert
            assertThat(quests).isEqualTo(1);
            assertThat(campaigns).isEqualTo(1);
            assertThat(skills).isEqualTo(1);
            assertThat(achievements).isEqualTo(1);
            assertThat(journal.opened()).containsExactly(player.getUniqueId());
            assertThat(campaignController.actions()).containsExactly("openOverview:none");
            assertThat(skillController.actions()).containsExactly("open:" + player.getUniqueId());
            assertThat(achievementController.actions()).containsExactly("open:" + player.getUniqueId());
        }
    }

    @Nested
    class Console {

        @Test
        void tellsTheConsoleThatOnlyPlayersCanOpenMenus() throws Exception {
            // Arrange
            var journal = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
            var navigator = MenuTestSupport.navigator(journal);
            var campaignController = new RecordingCampaignMenuController();
            var skillController = new RecordingSkillMenuController();
            var achievementController = new RecordingAchievementMenuController();
            CommandSender console = server.getConsoleSender();

            // Act
            int quests = execute("quests", new OpenQuestsMenuCommand(navigator,
                    new TestPlatformTaskScheduler()).createCommand(), console);
            int campaigns = execute("campaigns", new OpenCampaignMenuCommand(campaignController,
                    new TestPlatformTaskScheduler()).createCommand(), console);
            var skillsCommand = new OpenSkillsMenuCommand(skillController).createCommand();
            int skills = execute("skills", skillsCommand, console);
            int achievements = execute("achievements", new AchievementCommand(achievementController)
                    .createCommand(), console);

            // Assert
            assertThat(quests).isZero();
            assertThat(campaigns).isZero();
            assertThat(skills).isZero();
            assertThat(achievements).isZero();
            assertThat(io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages(
                    server.getConsoleSender())).containsOnly("Only players can open menus.").hasSize(4);
            assertThat(journal.opened()).isEmpty();
            assertThat(campaignController.actions()).isEmpty();
            assertThat(skillController.actions()).isEmpty();
            assertThat(achievementController.actions()).isEmpty();
        }
    }

    private static int execute(String input,
            com.mojang.brigadier.tree.LiteralCommandNode<CommandSourceStack> command,
            CommandSender sender) throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.getRoot().addChild(command);
        return dispatcher.execute(input, CommandSourceStackMock.from(sender));
    }
}
