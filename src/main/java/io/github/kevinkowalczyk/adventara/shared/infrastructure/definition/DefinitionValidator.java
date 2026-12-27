package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

/**
 * Checks raw definitions, so the mapper can trust them.
 *
 * @param <C> what the check needs to see: the config bean of a file, or one definition together with the
 *            catalogues it refers to
 */
@FunctionalInterface
public interface DefinitionValidator<C> {

    /** Adds every problem it finds and never stops at the first one. */
    void validate(C context, ConfigProblems problems);
}
