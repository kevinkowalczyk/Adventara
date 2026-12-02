package io.github.kevinkowalczyk.adventara.bukkit.gui.style;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;

/** Quiet, fixed-pitch feedback sounds shared by every menu. */
public final class MenuSounds {

    private static final Sound OPEN = sound("item.book.page_turn", 0.6f, 1.0f);
    private static final Sound CLICK = sound("ui.button.click", 0.25f, 1.2f);
    private static final Sound PAGE = sound("item.book.page_turn", 0.5f, 1.3f);
    private static final Sound SUCCESS = sound("entity.experience_orb.pickup", 0.5f, 1.1f);
    private static final Sound ERROR = sound("block.note_block.bass", 0.6f, 0.7f);

    private MenuSounds() {
    }

    public static void open(Player player) {
        player.playSound(OPEN);
    }

    public static void click(Player player) {
        player.playSound(CLICK);
    }

    public static void page(Player player) {
        player.playSound(PAGE);
    }

    public static void success(Player player) {
        player.playSound(SUCCESS);
    }

    public static void error(Player player) {
        player.playSound(ERROR);
    }

    private static Sound sound(String key, float volume, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch);
    }
}
