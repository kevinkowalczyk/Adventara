package de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

@Getter
public class DamageContext {

    private final Player attacker;
    private final Entity target;

    private double damage;
    private boolean critical;

    public DamageContext(Player attacker, Entity target, double damage) {
        this.attacker = attacker;
        this.target = target;
        this.damage = damage;
    }

    public void multiplyDamage(double multiplier) {
        this.damage *= multiplier;
    }

    public void addDamage(double amount) {
        this.damage += amount;
    }

    public void setCritical(boolean critical) {
        this.critical = critical;
    }
}