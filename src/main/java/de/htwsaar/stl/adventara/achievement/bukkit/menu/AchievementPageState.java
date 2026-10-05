package de.htwsaar.stl.adventara.achievement.bukkit.menu;

import java.util.List;

/** One menu's navigation state; only accessed in that player's context. */
public final class AchievementPageState {
    private int pageIndex;
    private String category;
    private AchievementStatusFilter status = AchievementStatusFilter.ALL;
    public int pageIndex() {
        return pageIndex;
    }

    public String category() {
        return category;
    }

    public AchievementStatusFilter status() {
        return status;
    }

    public void selectCategory(String category) {
        this.category = category;
        pageIndex = 0;
    }

    public void cycleCategory(List<String> categories, boolean backwards) {
        int currentIndex = category == null ? 0 : categories.indexOf(category) + 1;
        int nextIndex = Math.floorMod(currentIndex + (backwards ? -1 : 1), categories.size() + 1);
        selectCategory(nextIndex == 0 ? null : categories.get(nextIndex - 1));
    }

    public void selectStatus(AchievementStatusFilter status) {
        this.status = status;
        pageIndex = 0;
    }

    public void next(int pageCount) {
        pageIndex = Math.min(pageIndex + 1, pageCount - 1);
    }

    public void previous() {
        pageIndex = Math.max(0, pageIndex - 1);
    }

    public void clamp(int pageCount) {
        pageIndex = Math.clamp(pageIndex, 0, pageCount - 1);
    }
}
