package org.gradle.experimental.common;

import org.gradle.api.Project;
import org.gradle.testing.base.TestingExtension;

import java.util.List;
import java.util.Map;

/**
 * Shared linking logic for the ecosystem reactions, hosted in :common so every
 * ecosystem plugin can use it.
 */
public final class JvmSupport {

    private JvmSupport() {
    }

    /**
     * Fail-fast gate for non-template reactions: they never apply plugins themselves,
     * so the required plugin must already be there — applied by the template's reaction.
     */
    public static void requirePlugin(Project project, String pluginId, String facadeName) {
        if (!project.getPluginManager().hasPlugin(pluginId)) {
            throw new org.gradle.api.GradleException(
                    "'" + facadeName + "' requires the '" + pluginId + "' plugin on project '"
                            + project.getPath() + "', but it has not been applied. "
                            + "Applying it is the responsibility of the component's template reaction.");
        }
    }

    /**
     * The ecosystem convention: the default test suite uses JUnit Jupiter
     * unconditionally. A written {@code testing} block refines this (e.g. pins a version).
     */
    public static void useJUnitJupiterByDefault(Project project) {
        project.getPluginManager().withPlugin("java", plugin ->
                project.getExtensions().getByType(TestingExtension.class)
                        .getSuites().withType(org.gradle.api.plugins.jvm.JvmTestSuite.class)
                        .named("test")
                        .configure(org.gradle.api.plugins.jvm.JvmTestSuite::useJUnitJupiter));
    }

    /**
     * Adds each declaration to the named configuration. A String is a module
     * coordinate, a Symbol names a sibling project ({@code :name}), and the record
     * form carries an explicit project path.
     */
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

    /** Maps an application component's dependencies onto the main sourceset. */
    public static void linkMainDependencies(Project project, BasicDependencies dependencies) {
        addDependencies(project, "implementation", dependencies.implementation().getOrElse(List.of()));
        addDependencies(project, "compileOnly", dependencies.compileOnly().getOrElse(List.of()));
        addDependencies(project, "runtimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /** Maps a library component's dependencies (incl. api) onto the main sourceset. */
    public static void linkMainDependencies(Project project, LibraryDependencies dependencies) {
        addDependencies(project, "api", dependencies.api().getOrElse(List.of()));
        addDependencies(project, "implementation", dependencies.implementation().getOrElse(List.of()));
        addDependencies(project, "compileOnly", dependencies.compileOnly().getOrElse(List.of()));
        addDependencies(project, "runtimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /**
     * Configures the given test suites: an existing suite (e.g. the default {@code test})
     * is configured in place; an unknown name is registered and wired into {@code check}.
     */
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

    /** Applies a declared suite's junit version and per-suite dependencies. */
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
