package io.github.kevinkowalczyk.adventara.skills.domain.ability.model;

import java.util.Locale;

public enum AbilityValueFormat {
    CHANCE_PERCENT("Chance") {
        public String format(double value) {
            return String.format(Locale.ROOT, "%.0f%%", value * 100);
        }
    },
    MULTIPLIER("Multiplier") {
        public String format(double value) {
            return String.format(Locale.ROOT, "x%.2f", value);
        }
    },
    FLAT_AMOUNT("Bonus") {
        public String format(double value) {
            return String.format(Locale.ROOT, "+%.0f", value);
        }
    },
    DURATION_SECONDS("Duration") {
        @Override public String format(double value) {
            return value <= 0 ? "Locked" : String.format(Locale.ROOT, "%.0fs", value); }
    };

    private final String label;

    AbilityValueFormat(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public abstract String format(double value);
}