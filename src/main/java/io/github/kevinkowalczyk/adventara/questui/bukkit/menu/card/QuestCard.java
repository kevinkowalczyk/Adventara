package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.StatusStyle;
import java.util.List;
import java.util.Objects;

/**
 * A prepared, platform-free quest card.
 *
 * @param questId stable quest identifier
 * @param title display title including the status symbol
 * @param style status color and symbol
 * @param glint whether the card is in focus (ready to claim or tracked)
 * @param lore tooltip including the click hints of {@code actions}
 * @param actions clicks the card reacts to
 * @param iconKey namespaced item key of the icon
 * @param fallbackIconKey item key used when {@code iconKey} names no item
 */
public record QuestCard(
        QuestId questId,
        String title,
        StatusStyle style,
        boolean glint,
        Lore lore,
        List<QuestCardAction> actions,
        String iconKey,
        String fallbackIconKey
) {

    public QuestCard {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(lore, "lore");
        actions = List.copyOf(actions);
        Objects.requireNonNull(iconKey, "iconKey");
        Objects.requireNonNull(fallbackIconKey, "fallbackIconKey");
    }
}
