package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import java.util.ArrayList;
import java.util.List;
import net.milkbowl.vault.economy.AbstractEconomy;
import net.milkbowl.vault.economy.EconomyResponse;

/** Small Vault provider fake that records deposits made by Bukkit adapters. */
@SuppressWarnings("deprecation")
public final class RecordingEconomy extends AbstractEconomy {

    private final List<Deposit> deposits = new ArrayList<>();
    private EconomyResponse depositResponse = new EconomyResponse(
            0.0, 0.0, EconomyResponse.ResponseType.FAILURE, "No response configured");

    public void setDepositResponse(EconomyResponse response) {
        depositResponse = response;
    }

    public List<Deposit> deposits() {
        return List.copyOf(deposits);
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public String getName() {
        return "Recording economy";
    }

    @Override
    public boolean hasBankSupport() {
        return false;
    }

    @Override
    public int fractionalDigits() {
        return -1;
    }

    @Override
    public String format(double amount) {
        return Double.toString(amount);
    }

    @Override
    public String currencyNamePlural() {
        return "coins";
    }

    @Override
    public String currencyNameSingular() {
        return "coin";
    }

    @Override
    public boolean hasAccount(String playerName) {
        return false;
    }

    @Override
    public boolean hasAccount(String playerName, String worldName) {
        return false;
    }

    @Override
    public double getBalance(String playerName) {
        return 0.0;
    }

    @Override
    public double getBalance(String playerName, String worldName) {
        return 0.0;
    }

    @Override
    public boolean has(String playerName, double amount) {
        return false;
    }

    @Override
    public boolean has(String playerName, String worldName, double amount) {
        return false;
    }

    @Override
    public EconomyResponse withdrawPlayer(String playerName, double amount) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse withdrawPlayer(String playerName, String worldName, double amount) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse depositPlayer(String playerName, double amount) {
        deposits.add(new Deposit(playerName, amount));
        return depositResponse;
    }

    @Override
    public EconomyResponse depositPlayer(String playerName, String worldName, double amount) {
        deposits.add(new Deposit(playerName, amount));
        return depositResponse;
    }

    @Override
    public EconomyResponse createBank(String name, String playerName) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse deleteBank(String name) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse bankBalance(String name) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse bankHas(String name, double amount) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse bankWithdraw(String name, double amount) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse bankDeposit(String name, double amount) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse isBankOwner(String name, String playerName) {
        return unsupportedResponse();
    }

    @Override
    public EconomyResponse isBankMember(String name, String playerName) {
        return unsupportedResponse();
    }

    @Override
    public List<String> getBanks() {
        return List.of();
    }

    @Override
    public boolean createPlayerAccount(String playerName) {
        return false;
    }

    @Override
    public boolean createPlayerAccount(String playerName, String worldName) {
        return false;
    }

    private EconomyResponse unsupportedResponse() {
        return new EconomyResponse(
                0.0, 0.0, EconomyResponse.ResponseType.FAILURE, "Unsupported in test provider");
    }

    public record Deposit(String playerName, double amount) {
    }
}
