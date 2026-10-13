package de.htwsaar.stl.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import de.htwsaar.stl.adventara.achievement.bukkit.AchievementCommand;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuTarget;
import de.htwsaar.stl.adventara.campaign.bukkit.command.OpenCampaignMenuCommand;
import de.htwsaar.stl.adventara.quest.bukkit.commands.OpenQuestsMenuCommand;
import de.htwsaar.stl.adventara.skills.bukkit.commands.OpenSkillsMenuCommand;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MenuTestSupport;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.RecordingAchievementMenuController;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.RecordingCampaignMenuController;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.RecordingSkillMenuController;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;

class MenuOpenCommandsMockBukkitTest extends MockBukkitTestBase {

    @Test
    void questCampaignSkillAndAchievementCommandsReachTheirMenuEntryPoints() throws Exception {
        var player = server.addPlayer("MenuPlayer");
        var journal = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
        var navigator = MenuTestSupport.navigator(journal);
        var campaignController = new RecordingCampaignMenuController();
        var skillController = new RecordingSkillMenuController();
        var achievementController = new RecordingAchievementMenuController();

        assertThat(execute("quests", new OpenQuestsMenuCommand(navigator,
                new TestPlatformTaskScheduler()).createCommand(), player)).isEqualTo(1);
        assertThat(execute("campaigns", new OpenCampaignMenuCommand(campaignController,
                new TestPlatformTaskScheduler()).createCommand(), player)).isEqualTo(1);
        var skillsCommand = new OpenSkillsMenuCommand(skillController).createCommand();
        assertThat(execute("skills", skillsCommand, player)).isEqualTo(1);
        assertThat(execute("achievements", new AchievementCommand(achievementController)
                .createCommand(), player)).isEqualTo(1);

        assertThat(journal.opened()).containsExactly(player.getUniqueId());
        assertThat(campaignController.actions()).containsExactly("openOverview:none");
        assertThat(skillController.actions()).containsExactly("open:" + player.getUniqueId());
        assertThat(achievementController.actions()).containsExactly("open:" + player.getUniqueId());
    }

    @Test
    void menuCommandsTellTheConsoleThatOnlyPlayersCanOpenMenus() throws Exception {
        var journal = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
        var navigator = MenuTestSupport.navigator(journal);
        var campaignController = new RecordingCampaignMenuController();
        var skillController = new RecordingSkillMenuController();
        var achievementController = new RecordingAchievementMenuController();
        CommandSender console = server.getConsoleSender();

        assertThat(execute("quests", new OpenQuestsMenuCommand(navigator,
                new TestPlatformTaskScheduler()).createCommand(), console)).isZero();
        assertThat(execute("campaigns", new OpenCampaignMenuCommand(campaignController,
                new TestPlatformTaskScheduler()).createCommand(), console)).isZero();
        var skillsCommand = new OpenSkillsMenuCommand(skillController).createCommand();
        assertThat(execute("skills", skillsCommand, console)).isZero();
        assertThat(execute("achievements", new AchievementCommand(achievementController)
                .createCommand(), console)).isZero();

        assertThat(de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.messages(
                server.getConsoleSender())).containsOnly("Only players can open menus.").hasSize(4);
        assertThat(journal.opened()).isEmpty();
        assertThat(campaignController.actions()).isEmpty();
        assertThat(skillController.actions()).isEmpty();
        assertThat(achievementController.actions()).isEmpty();
    }

    private static int execute(String input,
            com.mojang.brigadier.tree.LiteralCommandNode<CommandSourceStack> command,
            CommandSender sender) throws Exception {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.getRoot().addChild(command);
        return dispatcher.execute(input, CommandSourceStackMock.from(sender));
    }
}
