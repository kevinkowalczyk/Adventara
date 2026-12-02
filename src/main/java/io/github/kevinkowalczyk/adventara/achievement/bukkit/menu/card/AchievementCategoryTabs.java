package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.bukkit.gui.Page;
import io.github.kevinkowalczyk.adventara.bukkit.gui.Pagination;
import java.util.ArrayList;
import java.util.List;

/** Four category tabs per header window, including All, without overwriting section tabs. */
public final class AchievementCategoryTabs {
    private AchievementCategoryTabs() { }

    public static Page<AchievementCategoryTab> page(List<String> categories, int page) {
        List<AchievementCategoryTab> tabs = new ArrayList<>();
        tabs.add(new AchievementCategoryTab(AchievementMenuTexts.ALL, null));
        categories.stream().distinct().sorted()
                .forEach(category -> tabs.add(new AchievementCategoryTab(category, category)));
        return new Pagination<AchievementCategoryTab>().page(tabs, page, 4);
    }
}
