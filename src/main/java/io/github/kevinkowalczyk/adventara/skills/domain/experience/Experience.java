package io.github.kevinkowalczyk.adventara.skills.domain.experience;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Fixed-point skill experience. One displayed XP equals 100 stored units. */
public final class Experience {
    public static final long UNITS_PER_XP = 100;

    private Experience() {}

    public static long fromWholeXp(long xp) {
        return Math.multiplyExact(xp, UNITS_PER_XP);
    }

    public static long multiply(long units, double multiplier) {
        return BigDecimal.valueOf(units)
                .multiply(BigDecimal.valueOf(multiplier))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    public static String format(long units) {
        return BigDecimal.valueOf(units)
                .divide(BigDecimal.valueOf(UNITS_PER_XP))
                .stripTrailingZeros()
                .toPlainString();
    }
}
