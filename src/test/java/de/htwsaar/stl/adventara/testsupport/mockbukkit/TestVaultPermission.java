package de.htwsaar.stl.adventara.testsupport.mockbukkit;

import net.milkbowl.vault.permission.Permission;
import org.bukkit.command.CommandSender;

/** Vault provider using MockBukkit's actual sender permissions. */
public final class TestVaultPermission extends Permission {

    @Override public String getName() { return "Test permissions"; }
    @Override public boolean isEnabled() { return true; }
    @Override public boolean hasSuperPermsCompat() { return true; }
    @Override public boolean has(CommandSender sender, String permission) {
        return sender.hasPermission(permission);
    }

    @Override
    public boolean playerHas(String world, String player, String permission) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean playerAdd(String world, String player, String permission) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean playerRemove(String world, String player, String permission) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean groupHas(String world, String group, String permission) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean groupAdd(String world, String group, String permission) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean groupRemove(String world, String group, String permission) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean playerInGroup(String world, String player, String group) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean playerAddGroup(String world, String player, String group) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean playerRemoveGroup(String world, String player, String group) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public String[] getPlayerGroups(String world, String player) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public String getPrimaryGroup(String world, String player) {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public String[] getGroups() {
        throw new UnsupportedOperationException("Not used by command tests");
    }

    @Override
    public boolean hasGroupSupport() {
        throw new UnsupportedOperationException("Not used by command tests");
    }
}
