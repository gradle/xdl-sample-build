package local.jvm;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.compile.JavaCompile;
import local.common.JvmSupport;
import local.common.JvmTestSuite;
import local.common.LibraryDependencies;
import local.common.Testing;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.jvm.toolchain.JavaToolchainService;
import org.gradle.testing.base.TestingExtension;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The helpers that build the targets of a component with {@link HasJavaTargets}, one source set and one feature
 * variant for each Java version.
 */
final class MultiTargetSupport {

    private MultiTargetSupport() {
    }

    static void setupCommonSourceSet(Project project, SourceSet commonSources) {
        commonSources.getJava().setSrcDirs(Collections.singleton(project.file("src/common/java")));
    }

    /**
     * Sets the toolchain of the project to the lowest of {@code versions}.
     *
     * @throws java.util.NoSuchElementException when {@code versions} is empty.
     */
    static void linkMinimumToolchain(Project project, Set<Integer> versions) {
        int min = versions.stream().mapToInt(Integer::intValue).min().orElseThrow();
        project.getExtensions().getByType(JavaPluginExtension.class)
                .getToolchain().getLanguageVersion().set(JavaLanguageVersion.of(min));
    }

    /**
     * The source set {@code java<version>} of the target {@code version}, which a feature variant of the component
     * uses. Its code compiles with the compiler of that version, against the output of {@code commonSources}. It
     * inherits the {@code implementation}, {@code compileOnly} and {@code runtimeOnly} dependencies of
     * {@code commonSources}, and not its {@code api} dependencies. {@code assemble} builds its output.
     */
    static SourceSet createTargetSourceSet(Project project, int version, SourceSet commonSources) {
        JavaPluginExtension javaExtension = project.getExtensions().getByType(JavaPluginExtension.class);
        SourceSet sourceSet = javaExtension.getSourceSets().create("java" + version);
        javaExtension.registerFeature("java" + version, feature -> feature.usingSourceSet(sourceSet));

        JavaToolchainService toolchains = project.getExtensions().getByType(JavaToolchainService.class);
        project.getTasks().named(sourceSet.getCompileJavaTaskName(), JavaCompile.class, task ->
                task.getJavaCompiler().set(toolchains.compilerFor(spec ->
                        spec.getLanguageVersion().set(JavaLanguageVersion.of(version)))));

        project.getConfigurations().getByName(sourceSet.getImplementationConfigurationName())
                .getDependencies().add(project.getDependencies().create(commonSources.getOutput()));

        extendConfiguration(project, sourceSet.getImplementationConfigurationName(), commonSources.getImplementationConfigurationName());
        extendConfiguration(project, sourceSet.getCompileOnlyConfigurationName(), commonSources.getCompileOnlyConfigurationName());
        extendConfiguration(project, sourceSet.getRuntimeOnlyConfigurationName(), commonSources.getRuntimeOnlyConfigurationName());

        project.getTasks().named("assemble").configure(task -> task.dependsOn(sourceSet.getOutput()));

        return sourceSet;
    }

    /**
     * Makes the configuration {@code name} extend from the configuration {@code extendedName}.
     *
     * @throws org.gradle.api.artifacts.UnknownConfigurationException when the project has no configuration named
     *     {@code name} or {@code extendedName}.
     */
    static void extendConfiguration(Project project, String name, String extendedName) {
        project.getConfigurations().getByName(name)
                .extendsFrom(project.getConfigurations().getByName(extendedName));
    }

    /**
     * Adds the dependencies of a target to its source set. The feature variant of a source set of
     * {@link #createTargetSourceSet} gives it an {@code api} configuration, also without the {@code java-library}
     * plugin.
     *
     * @throws org.gradle.api.artifacts.UnknownConfigurationException when {@code sourceSet} has no {@code api}
     *     configuration and {@code dependencies} declares an {@code api} dependency.
     */
    static void linkSourceSetDependencies(Project project, SourceSet sourceSet, LibraryDependencies dependencies) {
        JvmSupport.addDependencies(project, sourceSet.getApiConfigurationName(), dependencies.api().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getImplementationConfigurationName(), dependencies.implementation().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getCompileOnlyConfigurationName(), dependencies.compileOnly().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getRuntimeOnlyConfigurationName(), dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /**
     * Registers a suite {@code <name>Java<version>} for each suite {@code <name>} of {@code testing}. Its tests run
     * on Java {@code version}, as part of {@code check}, against the output of {@code targetSourceSet} and of the
     * {@code main} source set.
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
