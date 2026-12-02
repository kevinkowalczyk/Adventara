package io.github.kevinkowalczyk.adventara.bukkit.gui;

import java.util.List;
import java.util.Objects;

public final class Pagination<T> {

    public Page<T> page(List<T> entries, int page, int pageSize) {
        Objects.requireNonNull(entries, "entries");
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be greater than zero");
        }

        int maxPage = Math.max(0, (entries.size() - 1) / pageSize);
        int currentPage = Math.clamp(page, 0, maxPage);

        int start = currentPage * pageSize;
        int end = Math.min(start + pageSize, entries.size());

        return new Page<>(
                List.copyOf(entries.subList(start, end)),
                currentPage,
                maxPage
        );
    }
}
