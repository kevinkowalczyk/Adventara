package io.github.kevinkowalczyk.adventara.architecture;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

/** The features of the plugin and which feature a class belongs to, shared by the architecture rules. */
final class Features {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;

    /** Every feature may use the features before it, never the ones after it. */
    static final List<String> FEATURE_ORDER = List.of(
            "blocktracker", "playerdata", "debug", "gameplay", "bukkit", "npc", "encounters",
            "exploration", "skills", "quest", "dialogue", "campaign", "achievement", "delivery",
            "notification");

    /** Available to every feature; the root classes are platform-neutral helpers. */
    private static final Set<String> SHARED_PACKAGES = Set.of("shared", "jooq");
    private static final Set<String> SHARED_ROOT_CLASSES =
            Set.of("PlatformTaskScheduler", "TaskHandle", "GuiTextFormat");

    /** Knows all features on purpose: Spring configuration, entry point and generated event index. */
    private static final String BOOTSTRAP = "bootstrap";
    private static final String EVENT_INDEX = "AdventaraSubscriberIndex";
    private static final Set<String> ENTRY_POINTS = Set.of("Adventara", "PluginShutdown");

    private Features() {
    }

    /** The package directly below the base package; empty for root classes and foreign code. */
    static String featureOf(JavaClass type) {
        String packageName = type.getPackageName();
        return packageName.startsWith(BASE + ".")
                ? packageName.substring(BASE.length() + 1).split("\\.")[0] : "";
    }

    static int positionOf(JavaClass type) {
        return FEATURE_ORDER.indexOf(featureOf(type));
    }

    static boolean isShared(JavaClass type) {
        return !isComposition(type) && (SHARED_PACKAGES.contains(featureOf(type))
                || featureOf(type).isEmpty() && SHARED_ROOT_CLASSES.contains(outermostName(type)));
    }

    static boolean isComposition(JavaClass type) {
        return isWiring(type) || featureOf(type).isEmpty() && ENTRY_POINTS.contains(outermostName(type));
    }

    /** Spring configuration and the generated index, which reference concrete classes by design. */
    static boolean isWiring(JavaClass type) {
        return featureOf(type).equals(BOOTSTRAP) || outermostName(type).equals(EVENT_INDEX);
    }

    /** The name of a plugin class relative to the base package, with nested classes reported as their outermost class. */
    static String nameOf(JavaClass type) {
        String packageName = type.getPackageName();
        String prefix = packageName.startsWith(BASE + ".")
                ? packageName.substring(BASE.length() + 1) + "." : "";
        return prefix + outermostName(type);
    }

    /**
     * Describes the matching dependencies of a class on other plugin classes, once per pair of
     * outermost classes, so descriptions survive renamed methods and moved lines.
     */
    static Stream<String> dependenciesOf(JavaClass type, BiPredicate<JavaClass, JavaClass> matches) {
        return type.getDirectDependenciesFromSelf().stream()
                .map(Dependency::getTargetClass)
                .map(JavaClass::getBaseComponentType)
                .filter(target -> (target.getPackageName() + ".").startsWith(BASE + "."))
                .filter(target -> matches.test(type, target))
                .map(target -> nameOf(type) + " -> " + nameOf(target))
                .distinct();
    }

    private static String outermostName(JavaClass type) {
        String name = type.getPackageName().isEmpty()
                ? type.getName() : type.getName().substring(type.getPackageName().length() + 1);
        return name.split("\\$")[0];
    }
}
