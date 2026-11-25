package local.kmp;

import org.gradle.api.Project;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.Directory;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;
import local.common.BasicDependencies;
import local.common.JvmSupport;
import local.common.LibraryDependencies;
import org.jetbrains.kotlin.gradle.dsl.JvmTarget;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet;
import org.jetbrains.kotlin.gradle.plugin.KotlinTarget;
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinJvmCompilation;
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget;
import org.jetbrains.kotlin.gradle.targets.jvm.tasks.KotlinJvmTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shared linking logic for the KMP reactions. All wiring is eager: reactions run
 * in a restricted context where deferred container configuration is unavailable.
 */
final class KotlinSupport {

    private KotlinSupport() {
    }

    /** The default source set of a target's main compilation. */
    static KotlinSourceSet mainSourceSet(KotlinTarget target) {
        return target.getCompilations().getByName("main").getDefaultSourceSet();
    }

    /** Maps a library dependencies block (incl. api) onto a Kotlin source set. */
    static void linkSourceSetDependencies(Project project, KotlinSourceSet sourceSet, LibraryDependencies dependencies) {
        JvmSupport.addDependencies(project, sourceSet.getApiConfigurationName(), dependencies.api().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getImplementationConfigurationName(), dependencies.implementation().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getCompileOnlyConfigurationName(), dependencies.compileOnly().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getRuntimeOnlyConfigurationName(), dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /** Maps a basic dependencies block onto a Kotlin source set. */
    static void linkSourceSetDependencies(Project project, KotlinSourceSet sourceSet, BasicDependencies dependencies) {
        JvmSupport.addDependencies(project, sourceSet.getImplementationConfigurationName(), dependencies.implementation().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getCompileOnlyConfigurationName(), dependencies.compileOnly().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getRuntimeOnlyConfigurationName(), dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /**
     * Pins the jvm target's bytecode level to the declared JDK version, for Kotlin
     * and Java sources alike. Without it, both compilers would follow the JDK that
     * runs Gradle, and Kotlin falls back to its newest supported target when that
     * JDK is newer, which fails Kotlin's check that Java and Kotlin targets match.
     * Call it once every compilation of the target exists (after the custom test
     * suites are created): the Java side is set per compilation, eagerly.
     */
    static void configureJvmTarget(KotlinJvmTarget target, int jdkVersion) {
        target.getCompilerOptions().getJvmTarget()
                .set(JvmTarget.Companion.fromTarget(String.valueOf(jdkVersion)));
        for (KotlinJvmCompilation compilation : new ArrayList<>(target.getCompilations())) {
            TaskProvider<? extends JavaCompile> compileJava = compilation.getCompileJavaTaskProvider();
            if (compileJava != null) {
                compileJava.configure(task -> task.getOptions().getRelease().set(jdkVersion));
            }
        }
    }

    /**
     * KGP registers a jvmRun task for libraries too; disable it where running
     * makes no sense.
     */
    static void disableJvmRun(Project project) {
        if (project.getTasks().getNames().contains("jvmRun")) {
            project.getTasks().named("jvmRun").configure(task -> task.setEnabled(false));
        }
    }

    /**
     * Testing for a jvm target: common testing dependencies land on jvmTest, every
     * Kotlin JVM test task runs on the JUnit Platform, and each declared custom
     * suite becomes its own compilation + test task hooked into jvmTest.
     */
    static void linkJvmTesting(Project project, KotlinMultiplatformExtension kotlin,
                               KotlinJvmTarget target, KmpJvmTesting testing) {
        BasicDependencies dependencies = testing.dependencies().getOrNull();
        if (dependencies != null) {
            linkSourceSetDependencies(project, kotlin.getSourceSets().getByName("jvmTest"), dependencies);
        }

        if (project.getTasks().getNames().contains("jvmTest")) {
            project.getTasks().named("jvmTest", KotlinJvmTest.class)
                    .configure(KotlinJvmTest::useJUnitPlatform);
        }

        for (Map.Entry<String, Provider<KmpTestSuite>> entry : Map.of(
                "unitTest", testing.unitTest(),
                "functionalTest", testing.functionalTest()).entrySet()) {
            KmpTestSuite declared = entry.getValue().getOrNull();
            if (declared != null) {
                createTestSuite(project, target, entry.getKey(), declared);
            }
        }
    }

    /** One custom suite: a compilation associated with jvm test + its own test task. */
    private static void createTestSuite(Project project, KotlinJvmTarget target,
                                        String name, KmpTestSuite declared) {
        String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);

        // Conventional source root src/jvm<SuiteName>, overridable per suite.
        Directory sourceRoot = project.getLayout().getProjectDirectory()
                .dir(declared.sourceRoot().getOrElse("src/jvm" + capitalized));

        // Note: "register" won't work on this container — create eagerly.
        KotlinJvmCompilation suiteCompilation = target.getCompilations()
                .create("suite" + capitalized + "Compilation", compilation -> {
                    compilation.associateWith(target.getCompilations().getByName("test"));
                    compilation.getDefaultSourceSet().getKotlin().srcDir(sourceRoot);
                    BasicDependencies dependencies = declared.dependencies().getOrNull();
                    if (dependencies != null) {
                        linkSourceSetDependencies(project, compilation.getDefaultSourceSet(), dependencies);
                    }
                });

        TaskProvider<KotlinJvmTest> suiteTask = project.getTasks()
                .register("suite" + capitalized + "Test", KotlinJvmTest.class, task -> {
                    task.setTargetName(target.getName());
                    task.useJUnitPlatform();
                    task.dependsOn(suiteCompilation.getCompileTaskProvider());
                    task.setTestClassesDirs(suiteCompilation.getOutput().getClassesDirs());
                    ConfigurableFileCollection classpath = project.getObjects().fileCollection();
                    classpath.from(suiteCompilation.getOutput().getAllOutputs());
                    classpath.from(project.getConfigurations()
                            .getByName(suiteCompilation.getRuntimeDependencyConfigurationName()));
                    task.setClasspath(classpath);
                });

        // The custom suites are part of jvm testing.
        project.getTasks().named("jvmTest").configure(task -> task.dependsOn(suiteTask));
    }
}
