package io.github.kevinkowalczyk.adventara.bukkit.gui;

import java.util.List;

public record Page<T>(
        List<T> entries,
        int currentPage,
        int maxPage
) {
    public Page {
        entries = List.copyOf(entries);
    }

    public boolean hasPreviousPage() {
        return currentPage > 0;
    }

    public boolean hasNextPage() {
        return currentPage < maxPage;
    }
}
