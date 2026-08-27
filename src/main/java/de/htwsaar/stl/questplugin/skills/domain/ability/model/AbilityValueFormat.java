package de.htwsaar.stl.questplugin.skills.domain.ability.model;

public enum AbilityValueFormat {
    CHANCE_PERCENT("Chance") {
        public String format(double value) {
            return String.format("%.0f%%", value * 100);
        }
    },
    MULTIPLIER("Multiplier") {
        public String format(double value) {
            return String.format("x%.2f", value);
        }
    },
    FLAT_AMOUNT("Bonus") {
        public String format(double value) {
            return String.format("+%.0f", value);
        }
    },
    DURATION_SECONDS("Duration") {
        @Override public String format(double value) {
            return value <= 0 ? "Locked" : String.format("%.0fs", value); }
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