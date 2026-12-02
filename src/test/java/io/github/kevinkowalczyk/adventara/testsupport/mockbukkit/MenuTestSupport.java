package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuOpener;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

/** Real Spring providers and small recorders for menu integration tests. */
public final class MenuTestSupport {

    private MenuTestSupport() {
    }

    public static MenuNavigator navigator(MenuOpener... openers) {
        DefaultListableBeanFactory openerBeans = new DefaultListableBeanFactory();
        for (int index = 0; index < openers.length; index++) {
            openerBeans.registerSingleton("menuOpener" + index, openers[index]);
        }
        DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
        ActionbarArbiter arbiter = new ActionbarArbiter(
                blockerBeans.getBeanProvider(ActionbarBlocker.class));
        return new MenuNavigator(openerBeans.getBeanProvider(MenuOpener.class),
                new MenuFeedback(arbiter));
    }

    public static MenuFeedback feedback() {
        DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
        return new MenuFeedback(new ActionbarArbiter(
                blockerBeans.getBeanProvider(ActionbarBlocker.class)));
    }

    public static final class RecordingOpener implements MenuOpener {
        private final MenuTarget target;
        private final List<UUID> opened = new ArrayList<>();
        private final Lore summary;

        public RecordingOpener(MenuTarget target) {
            this(target, Lore.empty());
        }

        public RecordingOpener(MenuTarget target, Lore summary) {
            this.target = target;
            this.summary = summary;
        }

        @Override
        public MenuTarget target() {
            return target;
        }

        @Override
        public void open(Player player) {
            opened.add(player.getUniqueId());
        }

        @Override
        public Lore summary(UUID player) {
            return summary;
        }

        public List<UUID> opened() {
            return List.copyOf(opened);
        }
    }
}
