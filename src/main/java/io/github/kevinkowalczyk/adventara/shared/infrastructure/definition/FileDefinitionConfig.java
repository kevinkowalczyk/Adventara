package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

/**
 * Base of the config beans that have a definition file of their own. It remembers that file, so a
 * validator can name it. The accessors are no bean properties on purpose: YAML content cannot set them.
 */
public abstract class FileDefinitionConfig {

    private String sourceFile;

    /** @return folder and file name such as {@code quests/first_steps.yml}, or null if not read from a folder */
    public final String sourceFile() {
        return sourceFile;
    }

    final void loadedFrom(String file) {
        sourceFile = file;
    }
}
