package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import java.util.List;

/** Definitions could be read, but their content is wrong. The message lists every problem. */
public class InvalidDefinitionException extends RuntimeException {

    private final List<String> problems;

    public InvalidDefinitionException(String summary, List<String> problems) {
        super(summary + ":\n - " + String.join("\n - ", problems));
        this.problems = List.copyOf(problems);
    }

    /** @return one line per problem, in the order of the checks */
    public List<String> problems() {
        return problems;
    }
}
