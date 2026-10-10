package de.htwsaar.stl.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Set;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import org.springframework.stereotype.Service;

/** Guards application-owned contracts and the direction of adapter dependencies. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class PortsAndAdaptersRulesTest {

    private static final Set<String> EVENT_CONTRACTS = Set.of(
            LayerDependencyRulesTest.BASE_PACKAGE + ".shared.application.port.DomainEventPublisher",
            LayerDependencyRulesTest.BASE_PACKAGE + ".shared.application.port.DomainEventSubscriptions");

    private static final DescribedPredicate<JavaClass> APPLICATION_PORTS =
            new DescribedPredicate<>("application port contracts") {
                @Override
                public boolean test(JavaClass type) {
                    return isPort(type) && !type.getSimpleName().equals("package-info");
                }
            };

    private static final DescribedPredicate<JavaClass> IMPLEMENT_PORT =
            new DescribedPredicate<>("implement an application port") {
                @Override
                public boolean test(JavaClass type) {
                    return type.getAllRawInterfaces().stream()
                            .anyMatch(PortsAndAdaptersRulesTest::isPort);
                }
            };

    private static final DescribedPredicate<JavaClass> USE_FEATURE_PORT =
            new DescribedPredicate<>("use a feature capability port") {
                @Override
                public boolean test(JavaClass type) {
                    return type.getDirectDependenciesFromSelf().stream()
                            .anyMatch(dependency -> isPort(dependency.getTargetClass())
                                    && !EVENT_CONTRACTS.contains(dependency.getTargetClass().getName()));
                }
            };

    @ArchTest
    static final ArchRule portsShouldBePublicInterfaces = classes()
            .that(APPLICATION_PORTS)
            .should().beInterfaces()
            .andShould().bePublic();

    @ArchTest
    static final ArchRule namedPortsShouldBelongToTheApplication = classes()
            .that().areInterfaces()
            .and().haveNameMatching(".*(Port|Gateway)")
            .should().resideInAPackage("..application.port..");

    @ArchTest
    static final ArchRule portsShouldUseNeutralContracts = noClasses()
            .that(APPLICATION_PORTS)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.bukkit..", "io.papermc.paper..", "net.milkbowl.vault..",
                    "net.kyori.adventure..", "org.jooq..", "java.sql..", "javax.sql..",
                    "org.springframework..", "com.google.common.eventbus..",
                    "org.greenrobot.eventbus..",
                    "..bukkit..", "..infrastructure..", "..cache..", "..database..")
            .because("port signatures, including generic arguments, expose neutral data");

    @ArchTest
    static final ArchRule portImplementationsShouldBeAdapters = classes()
            .that().areNotInterfaces()
            .and(IMPLEMENT_PORT)
            .should().resideInAnyPackage("..bukkit.adapter..", "..infrastructure..")
            .because("the application owns the contract and outbound adapters implement it");

    @ArchTest
    static final ArchRule featurePortCoordinationShouldBelongToTheApplication = classes()
            .that().areAnnotatedWith(Service.class)
            .and(USE_FEATURE_PORT)
            .and(IMPLEMENT_PORT.negate())
            .should().resideInAPackage("..application..")
            .because("services coordinating feature capabilities are application use cases");

    @ArchTest
    static final ArchRule applicationsShouldPublishThroughAnEventPort = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("com.google.common.eventbus..")
            .because("infrastructure owns event transport and preserves synchronous semantics");

    @ArchTest
    static final ArchRule coreServicesShouldNotDependOnGuavaEvents = noClasses()
            .that().resideOutsideOfPackages(
                    "..bukkit..", LayerDependencyRulesTest.BASE_PACKAGE + ".bootstrap..",
                    LayerDependencyRulesTest.BASE_PACKAGE + ".shared.infrastructure.adapter..")
            .should().dependOnClassesThat().resideInAPackage("com.google.common.eventbus..")
            .because("core code uses event contracts even outside application packages");

    @ArchTest
    static final ArchRule guavaEventsShouldStayInTransportAdaptersAndBootstrap = noClasses()
            .that().resideOutsideOfPackages(
                    LayerDependencyRulesTest.BASE_PACKAGE + ".bootstrap..",
                    LayerDependencyRulesTest.BASE_PACKAGE + ".shared.infrastructure.adapter..")
            .should().dependOnClassesThat().resideInAPackage("com.google.common.eventbus..")
            .because("publication and subscription mechanics belong to the event transport");

    @ArchTest
    static final ArchRule concreteEventBusShouldOnlyBeUsedByItsAdaptersAndConfiguration = noClasses()
            .that().doNotHaveFullyQualifiedName(LayerDependencyRulesTest.BASE_PACKAGE
                    + ".shared.infrastructure.adapter.GreenrobotDomainEventPublisher")
            .and().doNotHaveFullyQualifiedName(LayerDependencyRulesTest.BASE_PACKAGE
                    + ".shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions")
            .and().doNotHaveFullyQualifiedName(LayerDependencyRulesTest.BASE_PACKAGE
                    + ".bootstrap.config.AppConfig")
            .should().dependOnClassesThat()
            .haveNameMatching("org\\.greenrobot\\.eventbus\\.EventBus(Builder)?")
            .because("all consumers publish and register through DomainEventPublisher and "
                    + "DomainEventSubscriptions; only the two transport adapters and AppConfig "
                    + "access the concrete bus, including its builder and global default instance");

    @ArchTest
    static final ArchRule coreShouldUseOnlyNativeSubscriberAnnotations = classes()
            .that().resideOutsideOfPackages(
                    LayerDependencyRulesTest.BASE_PACKAGE + ".bootstrap..",
                    LayerDependencyRulesTest.BASE_PACKAGE + ".shared.infrastructure.adapter..",
                    LayerDependencyRulesTest.BASE_PACKAGE + ".shared.infrastructure.event..")
            .should(onlyUseNativeSubscriberAnnotations());

    @ArchTest
    static void nativeSubscribersUsePostingAndDomainEventSignatures(JavaClasses importedClasses) {
        List<Method> subscriberMethods = importedClasses.stream()
                .flatMap(type -> type.getMethods().stream())
                .filter(method -> method.isAnnotatedWith(Subscribe.class))
                .map(method -> method.reflect())
                .toList();
        assertThat(subscriberMethods).isNotEmpty();

        subscriberMethods.forEach(PortsAndAdaptersRulesTest::assertPostingSubscriber);
    }

    @ArchTest
    static final ArchRule portsShouldNotDependOnServiceOrchestration = noClasses()
            .that(APPLICATION_PORTS)
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Service")
            .because("outbound contracts describe capabilities, not their calling use cases");

    @ArchTest
    static final ArchRule adaptersShouldNotDependOnConcreteApplicationServices = noClasses()
            .that().resideInAnyPackage("..bukkit.adapter..", "..infrastructure.adapter..")
            .should().dependOnClassesThat().areAnnotatedWith(Service.class)
            .because("adapter code uses contracts rather than concrete service orchestration");

    @ArchTest
    static final ArchRule applicationsShouldNotDispatchPlatformWork = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat()
            .haveFullyQualifiedName(PlatformTaskScheduler.class.getName())
            .because("platform adapters own player and region dispatch");

    @ArchTest
    static final ArchRule notificationCoordinationShouldUseNeutralMessages = noClasses()
            .that().resideInAPackage("..notification.application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.bukkit..", "io.papermc.paper..", "net.kyori.adventure..",
                    "..bukkit..", "..infrastructure..")
            .because("notification admission, ordering and delivery outcomes are independent "
                    + "of platform rendering");

    @ArchTest
    static final ArchRule notificationDataShouldNotContainExecutableRendering = noClasses()
            .that().resideInAPackage("..notification.application.model..")
            .should().dependOnClassesThat().resideInAnyPackage("java.util.function..")
            .because("queued messages are immutable data, not deferred render callbacks");

    @ArchTest
    static final ArchRule notificationDataShouldNotContainRunnableCallbacks = noClasses()
            .that().resideInAPackage("..notification.application.model..")
            .should().dependOnClassesThat().haveFullyQualifiedName(Runnable.class.getName())
            .because("notification payloads describe output without executing it");

    /** Matches the port package segment without accidentally including similarly named packages. */
    private static boolean isPort(JavaClass type) {
        return type.getPackageName().endsWith(".application.port")
                || type.getPackageName().contains(".application.port.");
    }

    private static ArchCondition<JavaClass> onlyUseNativeSubscriberAnnotations() {
        return new ArchCondition<>("use only Greenrobot subscriber annotations in core") {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                type.getDirectDependenciesFromSelf().stream()
                        .filter(dependency -> dependency.getTargetClass()
                                .getPackageName().startsWith("org.greenrobot.eventbus"))
                        .filter(dependency -> !dependency.getTargetClass()
                                .getName().equals(Subscribe.class.getName()))
                        .filter(dependency -> !dependency.getTargetClass()
                                .getName().equals(ThreadMode.class.getName()))
                        .forEach(dependency -> events.add(SimpleConditionEvent.violated(
                                type,
                                type.getName() + " depends on "
                                        + dependency.getTargetClass().getName())));
            }
        };
    }

    private static void assertPostingSubscriber(Method method) {
        Subscribe annotation = method.getAnnotation(Subscribe.class);
        assertThat(Modifier.isPublic(method.getModifiers())).isTrue();
        assertThat(Modifier.isStatic(method.getModifiers())).isFalse();
        assertThat(method.getReturnType()).isEqualTo(void.class);
        assertThat(method.getParameterCount()).isEqualTo(1);
        assertThat(DomainEvent.class.isAssignableFrom(method.getParameterTypes()[0])).isTrue();
        assertThat(annotation.threadMode()).isEqualTo(ThreadMode.POSTING);
        assertThat(annotation.sticky()).isFalse();
    }
}
