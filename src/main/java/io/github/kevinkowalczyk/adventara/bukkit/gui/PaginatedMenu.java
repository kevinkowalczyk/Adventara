package io.github.kevinkowalczyk.adventara.bukkit.gui;

public interface PaginatedMenu {

    boolean isPageButton(int slot);

    void changePage(int slot);

}