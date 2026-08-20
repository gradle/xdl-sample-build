package org.gradle.experimental.jvm;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.experimental.common.JvmSupport;
import org.gradle.experimental.common.JvmTestSuite;
import org.gradle.experimental.common.LibraryDependencies;
import org.gradle.experimental.common.Testing;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.jvm.toolchain.JavaToolchainService;
import org.gradle.testing.base.TestingExtension;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Multi-version target wiring for the jvmLibrary/jvmApplication templates.
 * Jvm-plugin-only; the shared linking logic lives in :common's {@link JvmSupport}.
 */
final class MultiTargetSupport {

    private MultiTargetSupport() {
    }

    /** The main sourceset holds the code shared by all targets: src/common/java. */
    static void setupCommonSourceSet(Project project, SourceSet commonSources) {
        commonSources.getJava().setSrcDirs(Collections.singleton(project.file("src/common/java")));
    }

    /** The component's toolchain is the minimum of the target versions. */
    static void linkMinimumToolchain(Project project, Set<Integer> versions) {
        int min = versions.stream().mapToInt(Integer::intValue).min().orElseThrow();
        project.getExtensions().getByType(JavaPluginExtension.class)
                .getToolchain().getLanguageVersion().set(JavaLanguageVersion.of(min));
    }

    /**
     * Creates the per-version sourceset + feature, pins its compiler to the target
     * toolchain, shares the common sources/dependencies, and hooks assemble.
     */
    static SourceSet createTargetSourceSet(Project project, int version, SourceSet commonSources) {
        JavaPluginExtension javaExtension = project.getExtensions().getByType(JavaPluginExtension.class);
        SourceSet sourceSet = javaExtension.getSourceSets().create("java" + version);
        javaExtension.registerFeature("java" + version, feature -> feature.usingSourceSet(sourceSet));

        JavaToolchainService toolchains = project.getExtensions().getByType(JavaToolchainService.class);
        project.getTasks().named(sourceSet.getCompileJavaTaskName(), JavaCompile.class, task ->
                task.getJavaCompiler().set(toolchains.compilerFor(spec ->
                        spec.getLanguageVersion().set(JavaLanguageVersion.of(version)))));

        // Depend on the common sources' output.
        project.getConfigurations().getByName(sourceSet.getImplementationConfigurationName())
                .getDependencies().add(project.getDependencies().create(commonSources.getOutput()));

        // Extend the common dependency scopes.
        extendConfiguration(project, sourceSet.getImplementationConfigurationName(), commonSources.getImplementationConfigurationName());
        extendConfiguration(project, sourceSet.getCompileOnlyConfigurationName(), commonSources.getCompileOnlyConfigurationName());
        extendConfiguration(project, sourceSet.getRuntimeOnlyConfigurationName(), commonSources.getRuntimeOnlyConfigurationName());

        // Assemble includes all targets.
        project.getTasks().named("assemble").configure(task -> task.dependsOn(sourceSet.getOutput()));

        return sourceSet;
    }

    /** Extends {@code name} from {@code extendedName}; both must already exist. */
    static void extendConfiguration(Project project, String name, String extendedName) {
        project.getConfigurations().getByName(name)
                .extendsFrom(project.getConfigurations().getByName(extendedName));
    }

    /** Maps a target's dependencies onto its sourceset (registerFeature created its api). */
    static void linkSourceSetDependencies(Project project, SourceSet sourceSet, LibraryDependencies dependencies) {
        JvmSupport.addDependencies(project, sourceSet.getApiConfigurationName(), dependencies.api().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getImplementationConfigurationName(), dependencies.implementation().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getCompileOnlyConfigurationName(), dependencies.compileOnly().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getRuntimeOnlyConfigurationName(), dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /**
     * Per-target testing: each declared suite becomes a suite named
     * {@code <name>Java<version>} that sees the target sourceset's output and runs
     * on that target's toolchain.
     */
    static void linkTargetTesting(Project project, int version, SourceSet targetSourceSet, Testing testing) {
        Map<String, JvmTestSuite> suites = testing.suites().getOrElse(Map.of());
        if (suites.isEmpty()) {
            return;
        }
        TestingExtension testingExtension = project.getExtensions().getByType(TestingExtension.class);
        JavaToolchainService toolchains = project.getExtensions().getByType(JavaToolchainService.class);
        suites.forEach((name, declared) -> {
            String suiteName = name + "Java" + version;
            var registered = testingExtension.getSuites().register(suiteName, org.gradle.api.plugins.jvm.JvmTestSuite.class, suite -> {
                JvmSupport.configureSuite(project, suite, declared);
                // The suite tests the target's classes plus the common classes.
                project.getDependencies().add(suite.getSources().getImplementationConfigurationName(),
                        targetSourceSet.getOutput());
                project.getDependencies().add(suite.getSources().getImplementationConfigurationName(),
                        project.getExtensions().getByType(JavaPluginExtension.class)
                                .getSourceSets().getByName("main").getOutput());
                suite.getTargets().all(target -> target.getTestTask().configure(task ->
                        task.getJavaLauncher().set(toolchains.launcherFor(spec ->
                                spec.getLanguageVersion().set(JavaLanguageVersion.of(version))))));
            });
            project.getTasks().named("check").configure(check -> check.dependsOn(registered));
        });
    }
}
