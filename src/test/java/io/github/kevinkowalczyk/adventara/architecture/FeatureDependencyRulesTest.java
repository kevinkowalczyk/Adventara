package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Collection;
import java.util.TreeSet;

/** Keeps the dependencies between features in one direction, which also rules out cycles. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class FeatureDependencyRulesTest {

    /**
     * To fix a violation, move the type to the earlier feature, or let the earlier feature declare an
     * outbound port that the later one implements.
     */
    @ArchTest
    static final ArchRule featuresShouldOnlyDependOnEarlierFeatures = classes()
            .should(onlyDependOnEarlierFeatures())
            .as("features should only depend on features before them in FEATURE_ORDER");

    /** A new top-level package needs a place in the order before the rule above can protect it. */
    @ArchTest
    static void everyClassShouldHaveAPlaceInTheFeatureOrder(JavaClasses classes) {
        assertThat(classes.stream()
                .filter(type -> Features.positionOf(type) < 0)
                .filter(type -> !Features.isShared(type) && !Features.isComposition(type))
                .map(JavaClass::getName))
                .as("classes outside of Features.FEATURE_ORDER")
                .isEmpty();
    }

    private static ArchCondition<JavaClass> onlyDependOnEarlierFeatures() {
        return new ArchCondition<>("only depend on earlier features") {
            /** Collected over all classes, so a pair of outermost classes is reported once. */
            private final Collection<String> violations = new TreeSet<>();

            @Override
            public void init(Collection<JavaClass> allObjectsToTest) {
                violations.clear();
            }

            @Override
            public void check(JavaClass type, ConditionEvents events) {
                if (!Features.isComposition(type)) {
                    Features.dependenciesOf(type, FeatureDependencyRulesTest::pointsToALaterFeature)
                            .forEach(violations::add);
                }
            }

            @Override
            public void finish(ConditionEvents events) {
                violations.forEach(violation ->
                        events.add(SimpleConditionEvent.violated(violation, violation)));
            }
        };
    }

    private static boolean pointsToALaterFeature(JavaClass type, JavaClass target) {
        return Features.isComposition(target)
                || !Features.isShared(target) && Features.positionOf(target) > Features.positionOf(type);
    }
}
