package local.common;

import org.gradle.api.Project;
import org.gradle.testing.base.TestingExtension;

import java.util.List;
import java.util.Map;

/**
 * The helpers that configure a project from the dependency and test suite records of the schema of this module.
 * The reactions of the ecosystem plugins call them.
 */
public final class JvmSupport {

    private JvmSupport() {
    }

    /**
     * Makes the {@code test} suite of {@code project} use JUnit Jupiter, in place of the JUnit 4 that Gradle gives
     * it. A {@code testing} block that a build author writes can set the version ({@link #configureSuite}).
     */
    public static void useJUnitJupiterByDefault(Project project) {
        project.getPluginManager().withPlugin("java", plugin ->
                project.getExtensions().getByType(TestingExtension.class)
                        .getSuites().withType(org.gradle.api.plugins.jvm.JvmTestSuite.class)
                        .named("test")
                        .configure(org.gradle.api.plugins.jvm.JvmTestSuite::useJUnitJupiter));
    }

    public static void addDependencies(Project project, String configurationName, List<DependencyDeclaration> declarations) {
        for (DependencyDeclaration declaration : declarations) {
            if (declaration instanceof DependencyDeclaration.StringValue module) {
                project.getDependencies().add(configurationName, module.value());
            } else if (declaration instanceof DependencyDeclaration.SymbolValue sibling) {
                project.getDependencies().add(configurationName,
                        project.getDependencies().project(Map.of("path", ":" + sibling.value())));
            } else if (declaration instanceof ProjectDependencyDeclaration path) {
                project.getDependencies().add(configurationName,
                        project.getDependencies().project(Map.of("path", path.project().get())));
            } else {
                throw new IllegalStateException("unexpected dependency declaration: " + declaration);
            }
        }
    }

    /** Adds {@code dependencies} to the configurations of the main source set. It requires the {@code java} plugin. */
    public static void linkMainDependencies(Project project, BasicDependencies dependencies) {
        addDependencies(project, "implementation", dependencies.implementation().getOrElse(List.of()));
        addDependencies(project, "compileOnly", dependencies.compileOnly().getOrElse(List.of()));
        addDependencies(project, "runtimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /**
     * Adds {@code dependencies} to the configurations of the main source set. It requires the {@code java-library}
     * plugin, which adds the {@code api} configuration.
     */
    public static void linkMainDependencies(Project project, LibraryDependencies dependencies) {
        addDependencies(project, "api", dependencies.api().getOrElse(List.of()));
        addDependencies(project, "implementation", dependencies.implementation().getOrElse(List.of()));
        addDependencies(project, "compileOnly", dependencies.compileOnly().getOrElse(List.of()));
        addDependencies(project, "runtimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /** Configures the test suites that {@code testing} declares. It requires the {@code java} plugin. */
    public static void linkTestSuites(Project project, Testing testing) {
        Map<String, JvmTestSuite> suites = testing.suites().getOrElse(Map.of());
        if (suites.isEmpty()) {
            return;
        }
        TestingExtension testingExtension = project.getExtensions().getByType(TestingExtension.class);
        suites.forEach((name, declared) -> {
            if (testingExtension.getSuites().getNames().contains(name)) {
                testingExtension.getSuites().named(name, org.gradle.api.plugins.jvm.JvmTestSuite.class,
                        suite -> configureSuite(project, suite, declared));
            } else {
                var registered = testingExtension.getSuites().register(name, org.gradle.api.plugins.jvm.JvmTestSuite.class,
                        suite -> configureSuite(project, suite, declared));
                project.getTasks().named("check").configure(check -> check.dependsOn(registered));
            }
        });
    }

    public static void configureSuite(Project project, org.gradle.api.plugins.jvm.JvmTestSuite suite, JvmTestSuite declared) {
        String version = declared.junitJupiterVersion().getOrNull();
        if (version != null) {
            suite.useJUnitJupiter(version);
        } else {
            suite.useJUnitJupiter();
        }
        BasicDependencies dependencies = declared.dependencies().getOrNull();
        if (dependencies != null) {
            addDependencies(project, suite.getSources().getImplementationConfigurationName(),
                    dependencies.implementation().getOrElse(List.of()));
            addDependencies(project, suite.getSources().getCompileOnlyConfigurationName(),
                    dependencies.compileOnly().getOrElse(List.of()));
            addDependencies(project, suite.getSources().getRuntimeOnlyConfigurationName(),
                    dependencies.runtimeOnly().getOrElse(List.of()));
        }
    }
}
