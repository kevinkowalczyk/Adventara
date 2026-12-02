package io.github.kevinkowalczyk.adventara.testsupport;

import org.bukkit.Input;

/** Immutable Bukkit input value for listener event tests. */
public record FixedInput(
        boolean forward,
        boolean backward,
        boolean left,
        boolean right,
        boolean jump,
        boolean sneak,
        boolean sprint
) implements Input {
    @Override
    public boolean isForward() {
        return forward;
    }

    @Override
    public boolean isBackward() {
        return backward;
    }

    @Override
    public boolean isLeft() {
        return left;
    }

    @Override
    public boolean isRight() {
        return right;
    }

    @Override
    public boolean isJump() {
        return jump;
    }

    @Override
    public boolean isSneak() {
        return sneak;
    }

    @Override
    public boolean isSprint() {
        return sprint;
    }
}

