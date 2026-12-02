package io.github.kevinkowalczyk.adventara.bukkit.gui;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * What a slot does per click. Each binding carries its hint label, so the visible hints are
 * generated from exactly the clicks that are handled. Bindings without a label stay unlisted,
 * e.g. navigation buttons whose name already says what they do.
 */
public record MenuAction(Map<ClickKind, Binding> bindings) {

    /** One handled click and its optional hint label. */
    public record Binding(String label, Runnable handler) {
        public Binding {
            Objects.requireNonNull(handler, "handler");
        }
    }

    public MenuAction {
        bindings = Map.copyOf(bindings);
    }

    /** @return an action that runs the handler on a left click without a hint */
    public static MenuAction onLeft(Runnable handler) {
        return builder().on(ClickKind.LEFT, null, handler).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public Optional<Runnable> handler(ClickKind click) {
        return Optional.ofNullable(bindings.get(click)).map(Binding::handler);
    }

    /** @return hints of all labeled bindings, ordered left, right, shift */
    public List<MenuHint> hints() {
        return bindings.entrySet().stream()
                .filter(entry -> entry.getValue().label() != null)
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new MenuHint(entry.getKey(), entry.getValue().label()))
                .toList();
    }

    public static final class Builder {

        private final Map<ClickKind, Binding> bindings = new EnumMap<>(ClickKind.class);

        public Builder on(ClickKind click, String label, Runnable handler) {
            bindings.put(Objects.requireNonNull(click, "click"), new Binding(label, handler));
            return this;
        }

        public Builder left(String label, Runnable handler) {
            return on(ClickKind.LEFT, label, handler);
        }

        public Builder right(String label, Runnable handler) {
            return on(ClickKind.RIGHT, label, handler);
        }

        public Builder shiftLeft(String label, Runnable handler) {
            return on(ClickKind.SHIFT_LEFT, label, handler);
        }

        public MenuAction build() {
            return new MenuAction(bindings);
        }
    }
}
